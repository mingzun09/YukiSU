package org.rouyashiki.yukisu.ui.kasumi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.icons.CouiIcons
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.YukiChipTabOption
import org.rouyashiki.yukisu.ui.kit.YukiChipTabRow
import org.rouyashiki.yukisu.ui.kit.YukiCompactTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiControlGroup
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiShapes
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.YukiTopBarIconButton

@Composable
internal fun kasumiCardShape(): Shape = YukiShapes.card()

@Composable
internal fun KasumiControlGroup(
    position: YukiItemPosition = YukiItemPosition.Only,
    content: @Composable ColumnScope.() -> Unit,
) {
    YukiControlGroup(position = position, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KasumiTopBar(
    onBack: () -> Unit,
    onRefresh: () -> Unit,
) {
    YukiCompactTopAppBar(
        title = {
            Text(
                stringResource(R.string.kasumi_title),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = { YukiTopBarBackButton(onBack = onBack) },
        actions = {
            YukiTopBarIconButton(
                onClick = onRefresh,
                icon = CouiIcons.Filled.Transfer,
                contentDescription = stringResource(R.string.kasumi_rules_refresh),
            )
        },
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    )
}

@Composable
internal fun KasumiLogActions(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
internal fun KasumiTabs(selected: KasumiTab, onSelect: (KasumiTab) -> Unit) {
    val options = KasumiTab.entries.map { tab ->
        YukiChipTabOption(
            key = tab,
            label = stringResource(tab.displayNameRes),
        )
    }
    YukiChipTabRow(
        items = options,
        selectedKey = selected,
        onSelect = onSelect,
    )
}
