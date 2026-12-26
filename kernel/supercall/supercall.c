#include "kasumi/internal/kasumi_entrypoints.h"
#include "infra/task_work.h"
#include "infra/mount_policy.h"
#include <asm/unistd.h>
#include <linux/anon_inodes.h>
#include <linux/capability.h>
#include <linux/compat.h>
#include <linux/cred.h>
#include <linux/err.h>
#include <linux/fdtable.h>
#include <linux/file.h>
#include <linux/fs.h>
#include <linux/kprobes.h>
#include <linux/mutex.h>
#include <linux/rcupdate.h>
#include <linux/seccomp.h>
#include <linux/slab.h>
#include <linux/stddef.h>
#include <linux/syscalls.h>
#include <linux/task_work.h>
#include <linux/uaccess.h>
#include <linux/version.h>

#include "policy/allowlist.h"
#include "arch.h"
#include "hook/syscall_hook.h"
#include "hook/tp_marker.h"
#include "infra/hook_lifetime.h"
#include "policy/feature.h"
#include "feature/selinux_hide.h"
#include "infra/file_wrapper.h"
#include "feature/kernel_umount.h"
#include "klog.h" // IWYU pragma: keep
#include "runtime/ksud.h"
#include "manager/manager_identity.h"
#include "infra/seccomp_cache.h"
#include "selinux/selinux.h"
#include "sulog/event.h"
#include "sulog/fd.h"
#include "supercall/supercall.h"
#include "supercall/internal.h"
#include "hook/syscall_hook_manager.h"

#ifdef CONFIG_KSU_SUPERKEY
#include "manager/superkey.h"
#endif // #ifdef CONFIG_KSU_SUPERKEY

#define KSU_DRIVER_PERMISSION_SU_SESSION (1UL << 0)

struct ksu_install_fd_tw {
	struct callback_head cb;
	int __user *outp;
};

static void ksu_install_fd_tw_func(struct callback_head *cb)
{
	struct ksu_install_fd_tw *tw =
	    container_of(cb, struct ksu_install_fd_tw, cb);
	int fd = ksu_install_fd();
	pr_info("[%d] install ksu fd: %d\n", current->pid, fd);

	if (copy_to_user(tw->outp, &fd, sizeof(fd))) {
		pr_err("install ksu fd reply err\n");
#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 11, 0)
		close_fd(fd);
#else
		ksys_close(fd);
#endif // #if LINUX_VERSION_CODE >= KERNEL_VERSIO...
	}

	kfree(tw);

	module_put(THIS_MODULE);
}

#ifdef CONFIG_KSU_SUPERKEY
static void ksu_superkey_prepare_current_process(void)
{
	struct task_struct *p = current;
	struct task_struct *t;

	if (current->seccomp.mode == SECCOMP_MODE_FILTER &&
	    current->seccomp.filter) {
		spin_lock_irq(&current->sighand->siglock);
		ksu_seccomp_allow_cache(current->seccomp.filter, __NR_reboot);
		spin_unlock_irq(&current->sighand->siglock);
	}

	rcu_read_lock();
	for_each_thread(p, t)
	{
		ksu_mark_task(t, true);
	}
	rcu_read_unlock();
}

// Task work for SuperKey authentication and fd installation
struct ksu_superkey_auth_tw {
	struct callback_head cb;
	struct ksu_superkey_reboot_cmd __user *cmd_user;
};

static void ksu_superkey_auth_tw_func(struct callback_head *cb)
{
	struct ksu_superkey_auth_tw *tw =
	    container_of(cb, struct ksu_superkey_auth_tw, cb);
	struct ksu_superkey_reboot_cmd cmd;
	int fd = -1;
	int result = -EACCES;

	// Copy command from userspace
	if (copy_from_user(&cmd, tw->cmd_user, sizeof(cmd))) {
		pr_err("superkey auth: copy_from_user failed\n");
		kfree(tw);
		module_put(THIS_MODULE);
		return;
	}

	// Ensure null termination
	cmd.superkey[sizeof(cmd.superkey) - 1] = '\0';

	// Authenticate with SuperKey
	if (verify_superkey(cmd.superkey)) {
		// Authentication successful
		uid_t uid = current_uid().val;
		superkey_on_auth_success(uid);
		ksu_set_manager_uid(uid);
		ksu_superkey_prepare_current_process();

		// Install fd
		fd = ksu_install_fd();
		if (fd >= 0) {
			result = 0;
			pr_info("SuperKey auth: fd %d installed for uid %d\n",
				fd, uid);
		} else {
			result = fd;
			pr_err("SuperKey auth: failed to install fd: %d\n", fd);
		}
	} else {
		// Silent fail - don't reveal KSU existence
		superkey_on_auth_fail();
		kfree(tw);
		module_put(THIS_MODULE);
		return;
	}

	// Write result back to userspace
	cmd.result = result;
	cmd.fd = fd;
	if (copy_to_user(tw->cmd_user, &cmd, sizeof(cmd))) {
		pr_err("superkey auth: copy_to_user failed\n");
		if (fd >= 0) {
#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 11, 0)
			close_fd(fd);
#else
			ksys_close(fd);
#endif // #if LINUX_VERSION_CODE >= KERNEL_VERSIO...
		}
	}

	kfree(tw);

	module_put(THIS_MODULE);
}
#endif // #ifdef CONFIG_KSU_SUPERKEY

// downstream: make sure to pass arg as reference, this can allow us to extend
// things.
static int ksu_handle_sys_reboot(int magic1, int magic2, unsigned int cmd,
				 void __user **arg)
{
	struct ksu_install_fd_tw *tw;

	if (magic1 != KSU_INSTALL_MAGIC1)
		return 0;

#ifdef CONFIG_KSU_DEBUG
	pr_info("sys_reboot: intercepted call! magic: 0x%x id: %d\n", magic1,
		magic2);
#endif // #ifdef CONFIG_KSU_DEBUG

	// Check if this is a request to install KSU fd
	if (magic2 == KSU_INSTALL_MAGIC2) {
		tw = kzalloc(sizeof(*tw), GFP_ATOMIC);
		if (!tw)
			return 0;

		tw->outp = (int __user *)*arg;
		tw->cb.func = ksu_install_fd_tw_func;

		if (ksu_task_work_add(current, &tw->cb)) {
			kfree(tw);
			pr_warn("install fd add task_work failed\n");
		}

		return 0;
	}

#ifdef CONFIG_KSU_SUPERKEY
	// Check if this is a SuperKey authentication request
	if (magic2 == KSU_SUPERKEY_MAGIC2) {
		struct ksu_superkey_auth_tw *sk_tw =
		    kzalloc(sizeof(*sk_tw), GFP_ATOMIC);
		if (!sk_tw)
			return 0;

		sk_tw->cmd_user = (struct ksu_superkey_reboot_cmd __user *)*arg;
		sk_tw->cb.func = ksu_superkey_auth_tw_func;

		if (ksu_task_work_add(current, &sk_tw->cb)) {
			kfree(sk_tw);
			pr_warn("superkey auth add task_work failed\n");
		}

		return 0;
	}
#endif // #ifdef CONFIG_KSU_SUPERKEY

	// extensions

	return 0;
}

// Reboot hook for installing fd
static int reboot_handler_pre(struct kprobe *p, struct pt_regs *regs)
{
	struct pt_regs *real_regs = PT_REAL_REGS(regs);
	int magic1 = (int)PT_REGS_SYSCALL_PARM1(real_regs);
	int magic2 = (int)PT_REGS_PARM2(real_regs);
	int cmd = (int)PT_REGS_PARM3(real_regs);
	void __user **arg = (void __user **)&PT_REGS_SYSCALL_PARM4(real_regs);

	return ksu_handle_sys_reboot(magic1, magic2, cmd, arg);
}

static struct kprobe reboot_kp = {
    .symbol_name = REBOOT_SYMBOL,
    .pre_handler = reboot_handler_pre,
};

// SuperKey prctl authentication
#ifdef CONFIG_KSU_SUPERKEY
static syscall_fn_t orig_sys_prctl;
static DEFINE_MUTEX(prctl_hook_lock);
static bool prctl_hook_registered;

static void ksu_superkey_handle_prctl_auth(unsigned long arg2)
{
	struct ksu_superkey_prctl_cmd __user *cmd_user =
	    (struct ksu_superkey_prctl_cmd __user *)arg2;
	struct ksu_superkey_prctl_cmd cmd;
	uid_t uid;
	int fd = -1;
	int result = -EACCES;
	s64 now;
	s64 delta;

	if (!cmd_user || copy_from_user(&cmd, cmd_user, sizeof(cmd))) {
		pr_err("superkey prctl auth: copy_from_user failed\n");
		return;
	}

	cmd.superkey[sizeof(cmd.superkey) - 1] = '\0';

	/*
	 * Replay window: accept timestamps within the last 30 seconds and allow
	 * up to 5 seconds of clock skew from NTP step adjustments. Outside the
	 * window is treated as a verification failure with silent-fail
	 * semantics preserved.
	 */
	now = ktime_get_real_seconds();
	delta = now - (s64)cmd.timestamp;
	if (delta < -5 || delta > 30) {
		pr_info("superkey prctl auth: timestamp out of window "
			"(delta=%lld)\n",
			delta);
		superkey_on_auth_fail();
		return;
	}

	if (!verify_superkey(cmd.superkey)) {
		// Silent fail - don't reveal KSU existence
		superkey_on_auth_fail();
		return;
	}

	// Authentication successful
	uid = current_uid().val;
	superkey_on_auth_success(uid);
	ksu_set_manager_uid(uid);
	ksu_superkey_prepare_current_process();

	fd = ksu_install_fd();
	if (fd >= 0) {
		result = 0;
		pr_info("SuperKey prctl auth: fd %d installed for uid %d\n",
			fd, uid);
	} else {
		result = fd;
		pr_err("SuperKey prctl auth: failed to install fd: %d\n", fd);
	}

	cmd.result = result;
	cmd.fd = fd;
	if (copy_to_user(cmd_user, &cmd, sizeof(cmd))) {
		pr_err("superkey prctl auth: copy_to_user failed\n");
		if (fd >= 0) {
#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 11, 0)
			close_fd(fd);
#else
			ksys_close(fd);
#endif // #if LINUX_VERSION_CODE >= KERNEL_VERSIO...
		}
	}
}

// prctl hook handler for SuperKey authentication
// prctl(option, arg2, arg3, arg4, arg5)
// We use: prctl(KSU_PRCTL_SUPERKEY_AUTH, &cmd_struct, 0, 0, 0)
//     or: prctl(KSU_PRCTL_GET_FD, &fd_cmd, 0, 0, 0)
static void ksu_handle_prctl_superkey(int option, unsigned long arg2)
{
	// Handle KSU_PRCTL_GET_FD - get driver fd for already authenticated
	// manager
	if (option == KSU_PRCTL_GET_FD) {
		struct ksu_prctl_get_fd_cmd __user *cmd_user =
		    (struct ksu_prctl_get_fd_cmd __user *)arg2;
		struct ksu_prctl_get_fd_cmd cmd;

		// Security: Check if caller is authenticated manager
		// IMPORTANT: Do NOT return -EPERM or any error that reveals KSU
		// existence Just silently pass through to avoid side-channel
		if (!is_manager()) {
			return;
		}

		// Open driver fd for authenticated manager
		cmd.fd = ksu_install_fd();
		if (cmd.fd >= 0) {
			cmd.result = 0;
			pr_info("prctl get_fd: success, fd=%d for uid=%d\n",
				cmd.fd, current_uid().val);
		} else {
			cmd.result = cmd.fd;
			cmd.fd = -1;
			pr_err("prctl get_fd: failed to open fd for uid=%d\n",
			       current_uid().val);
		}

		if (copy_to_user(cmd_user, &cmd, sizeof(cmd))) {
			// Failed to copy, must close the fd we just opened
			if (cmd.fd >= 0) {
				pr_err("prctl get_fd: copy_to_user failed, "
				       "closing fd=%d\n",
				       cmd.fd);
#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 11, 0)
				close_fd(cmd.fd);
#else
				ksys_close(cmd.fd);
#endif // #if LINUX_VERSION_CODE >= KERNEL_VERSIO...
			}
		}

		return;
	}

	if (option != KSU_PRCTL_SUPERKEY_AUTH)
		return;

	pr_info("prctl superkey auth request from uid %d, pid %d\n",
		current_uid().val, current->pid);
	ksu_superkey_handle_prctl_auth(arg2);
}

/*
 * Intercept __NR_prctl directly via sys_call_table patching rather than TSR:
 * TSR only redirects tasks marked with TIF_KSU_SYSCALL_TRACEPOINT_REDIRECT,
 * whereas an unauthenticated manager process requesting SuperKey auth is
 * explicitly unmarked. Direct syscall table interception runs in normal
 * sleepable process context for every process without planting kprobe
 * breakpoints or colliding with YukiZygisk's LSM task_prctl hook.
 */
static long __nocfi ksu_sys_prctl_impl(const struct pt_regs *regs)
{
	int option = (int)PT_REGS_SYSCALL_PARM1(regs);
	unsigned long arg2 = PT_REGS_PARM2(regs);
	syscall_fn_t orig = READ_ONCE(orig_sys_prctl);

	if (unlikely(option == KSU_PRCTL_SUPERKEY_AUTH ||
		     option == KSU_PRCTL_GET_FD)) {
		ksu_handle_prctl_superkey(option, arg2);
	}
	return orig ? orig(regs) : -ENOSYS;
}

static long __nocfi ksu_sys_prctl(const struct pt_regs *regs)
{
	int index = ksu_hook_enter(KSU_HOOK_INITRC);
	long ret = ksu_sys_prctl_impl(regs);

	ksu_hook_leave(KSU_HOOK_INITRC, index);
	return ret;
}

void ksu_superkey_unregister_prctl_hook(void)
{
	mutex_lock(&prctl_hook_lock);
	if (prctl_hook_registered) {
		ksu_syscall_table_unhook(__NR_prctl);
		prctl_hook_registered = false;
		pr_info("SuperKey: prctl syscall table hook unregistered\n");
	}
	mutex_unlock(&prctl_hook_lock);
}

void ksu_superkey_register_prctl_hook(void)
{
	int rc;

	if (!superkey_is_set())
		return;

	mutex_lock(&prctl_hook_lock);
	if (!prctl_hook_registered) {
		rc = ksu_syscall_table_hook(__NR_prctl, ksu_sys_prctl,
					    &orig_sys_prctl);
		if (rc) {
			pr_err("SuperKey: prctl syscall table hook failed: "
			       "%d\n",
			       rc);
		} else {
			prctl_hook_registered = true;
			pr_info(
			    "SuperKey: prctl syscall table hook registered\n");
		}
	}
	mutex_unlock(&prctl_hook_lock);
}
#endif // #ifdef CONFIG_KSU_SUPERKEY

void ksu_supercalls_init(void)
{
	int rc;

	ksu_supercall_dump_commands();
	rc = register_kprobe(&reboot_kp);
	if (rc) {
		pr_err("reboot kprobe failed: %d\n", rc);
	} else {
		pr_info("reboot kprobe registered successfully\n");
	}

	// SuperKey prctl syscall table hook - only register when SuperKey is
	// configured.
#ifdef CONFIG_KSU_SUPERKEY
	if (superkey_is_set()) {
		ksu_superkey_register_prctl_hook();
	} else {
		pr_info("SuperKey: no SuperKey configured, prctl hook not "
			"registered (signature-only mode)\n");
	}
#endif // #ifdef CONFIG_KSU_SUPERKEY
}

void ksu_supercalls_exit(void)
{
	ksu_mount_policy_reset();
	rcu_barrier();
	unregister_kprobe(&reboot_kp);
#ifdef CONFIG_KSU_SUPERKEY
	ksu_superkey_unregister_prctl_hook();
#endif // #ifdef CONFIG_KSU_SUPERKEY
}

// IOCTL dispatcher
static long anon_ksu_ioctl(struct file *filp, unsigned int cmd,
			   unsigned long arg)
{
	return ksu_supercall_handle_ioctl(filp, cmd, (void __user *)arg);
}

#ifdef CONFIG_COMPAT
static long anon_ksu_compat_ioctl(struct file *filp, unsigned int cmd,
				  unsigned long arg)
{
	return ksu_supercall_handle_ioctl(filp, cmd, compat_ptr(arg));
}
#endif // #ifdef CONFIG_COMPAT

// File release handler
static int anon_ksu_release(struct inode *inode, struct file *filp)
{
	struct ksu_driver_context *context = filp->private_data;

	kasumi_transaction_release(context->transaction);
	kfree(context);
	pr_info("ksu fd released\n");
	return 0;
}

// File operations structure
static const struct file_operations anon_ksu_fops = {
    .owner = THIS_MODULE,
    .unlocked_ioctl = anon_ksu_ioctl,
#ifdef CONFIG_COMPAT
    .compat_ioctl = anon_ksu_compat_ioctl,
#endif // #ifdef CONFIG_COMPAT
    .release = anon_ksu_release,
};

static int ksu_install_fd_with_permissions(unsigned int fd_flags,
					   unsigned long permissions)
{
	struct ksu_driver_context *context;
	struct file *filp;
	const char *name;
	int fd;

	context = kzalloc(sizeof(*context), GFP_KERNEL);
	if (!context)
		return -ENOMEM;

	context->permissions = permissions;
	name = permissions & KSU_DRIVER_PERMISSION_SU_SESSION
		   ? "[ksu_driver_su]"
		   : "[ksu_driver]";

	fd = get_unused_fd_flags(fd_flags);
	if (fd < 0) {
		pr_err("ksu_install_fd: failed to get unused fd\n");
		kfree(context);
		return fd;
	}

	filp = anon_inode_getfile(name, &anon_ksu_fops, context, O_RDWR);
	if (IS_ERR(filp)) {
		pr_err("ksu_install_fd: failed to create anon inode file\n");
		put_unused_fd(fd);
		kfree(context);
		return PTR_ERR(filp);
	}

	// Install fd
	fd_install(fd, filp);

	pr_info("ksu fd installed: %d for pid %d\n", fd, current->pid);

	return fd;
}

int ksu_install_fd(void)
{
	return ksu_install_fd_with_permissions(O_CLOEXEC, 0);
}

int ksu_install_su_fd(void)
{
	return ksu_install_fd_with_permissions(
	    O_CLOEXEC, KSU_DRIVER_PERMISSION_SU_SESSION);
}

bool ksu_is_su_session_fd(const struct file *filp)
{
	const struct ksu_driver_context *context = filp->private_data;

	return context &&
	       (context->permissions & KSU_DRIVER_PERMISSION_SU_SESSION);
}
