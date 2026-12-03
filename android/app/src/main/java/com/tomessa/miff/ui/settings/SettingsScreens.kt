package com.tomessa.miff.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tomessa.miff.R
import com.tomessa.miff.data.settings.ProvidedLanguages
import com.tomessa.miff.domain.settings.AppLanguage
import com.tomessa.miff.navigation.InternalDestinations
import com.tomessa.miff.ui.components.miffBottomInsets
import com.tomessa.miff.ui.components.miffTopInsets
import com.tomessa.miff.ui.theme.ShadowDefault
import com.tomessa.miff.ui.theme.ShapeMd
import com.tomessa.miff.ui.theme.Spacing
import com.tomessa.miff.ui.theme.colorActionPrimary
import com.tomessa.miff.ui.theme.colorActionPrimaryTint20
import com.tomessa.miff.ui.theme.colorBgCanvas
import com.tomessa.miff.ui.theme.colorBgSurface
import com.tomessa.miff.ui.theme.colorBorderStrong
import com.tomessa.miff.ui.theme.colorTextDescription
import com.tomessa.miff.ui.theme.colorTextForm
import com.tomessa.miff.ui.theme.miffShadow
import com.tomessa.miff.ui.theme.textBodyBold16
import com.tomessa.miff.ui.theme.textBodyRegular
import com.tomessa.miff.ui.theme.textBodyRegular14
import com.tomessa.miff.ui.theme.textDisplayTitle

/**
 * Frame of the Settings screens (mockups "reglages"): a white bar with the back arrow at the start and the title centred,
 * then the content, which scrolls (large fonts, landscape, keyboard). The tab bar is not shown here, like in the mockups.
 * [paneTitle] names the screen for the screen reader.
 */
@Composable
fun SettingsScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** The title of the bar: bold on the deletion of the account (mockups 02 to 06), the usual title elsewhere. */
    titleStyle: TextStyle = textDisplayTitle,
    /**
     * A footer pinned under the scrolling content (the buttons of the deletion of the account): it keeps the safe areas of the
     * bottom (navigation bar, keyboard) together with the body, so that nothing is padded twice.
     */
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    /** A button at the END of the bar (the menu of the centre of notifications): 48 dp, aligned by the caller with [BoxScope.align]. */
    endAction: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colorBgCanvas)
                .semantics { paneTitle = title },
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .miffShadow(ShadowDefault, RectangleShape)
                    .background(colorBgSurface)
                    .miffTopInsets()
                    .heightIn(min = TopBarHeight),
            contentAlignment = Alignment.Center,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart).size(Spacing.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.auth_back_a11y),
                    tint = colorActionPrimary,
                )
            }
            Text(
                text = title,
                style = titleStyle,
                color = colorTextForm,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .padding(horizontal = Spacing.minTouchTarget + Spacing.xs)
                        .semantics { heading() },
            )
            endAction?.invoke(this)
        }
        // At the largest font sizes a pinned footer would eat the screen: it moves into the scrolling flow (mockup notes, criterion SC49).
        val footerInFlow = footer != null && LocalDensity.current.fontScale >= LARGE_FONT_SCALE
        if (footer == null || footerInFlow) {
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .miffBottomInsets()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.l, vertical = Spacing.m),
            ) {
                content()
                if (footer != null) footer()
            }
        } else {
            Column(modifier = Modifier.weight(1f).fillMaxWidth().miffBottomInsets()) {
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = Spacing.l, vertical = Spacing.m),
                    content = content,
                )
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.s),
                    content = footer,
                )
            }
        }
    }
}

private val TopBarHeight = 56.dp

/** From this font scale on, the footer of a screen with pinned buttons scrolls with the content. */
private const val LARGE_FONT_SCALE = 1.8f

/** One line of the Settings list: a pale blue tile with the icon, the title and its one-line help, and the chevron. */
@Composable
private fun SettingsRow(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ShapeMd)
                .heightIn(min = RowMinHeight)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics(mergeDescendants = true) {}
                .padding(vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Box(
            modifier = Modifier.size(Spacing.xl + Spacing.s).background(colorActionPrimaryTint20, ShapeMd),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painter = painterResource(icon), contentDescription = null, tint = colorActionPrimary)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = textBodyBold16, color = colorTextForm)
            Text(text = subtitle, style = textBodyRegular14, color = colorTextDescription)
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_end),
            contentDescription = null,
            tint = colorTextDescription,
        )
    }
}

private val RowMinHeight = Spacing.minTouchTarget + Spacing.l

/**
 * Settings list (mockup "reglages", ticket ONB-3a, criterion A4): My information, My account, Language, Notifications (NOTIF-2A: it revises decision
 * Q6, because reminders now exist), Privacy (ONB-3b), and "À propos et aide" as the LAST LINE of the list (decision of the PM, 2026-11-13). Nothing else in the list: no price, no "Supprimer mon
 * compte" line (it lives INSIDE "Mon compte"). The ONLY other thing is the Miff+ banner ([banner], ticket reglages-banniere-miff-plus.md, which replaces the old "no Premium banner in the Settings"
 * rule A4/B5 of feed-profil-reglages.md): a card, not a line, as the FIRST element of the scrolling content, above the first row (decision of the PM, 2026-12-02; it was first asked as the last
 * element, 2026-12-01). "À propos et aide" therefore stays the last element of the screen.
 *
 * RESTRICTED list (decision of the PM, 2026-11-07, for a person with no Miff yet): [onOpenMyInfo] and [onOpenLanguage] are null and their
 * rows are not drawn; only "Mon compte", "Confidentialité" and "À propos et aide" remain. [onOpenSubscription] is never given there.
 *
 * The "Abonnement" line (ticket ABO-1, mockup "reglages -2") is drawn ONLY when [onOpenSubscription] is given: for everybody when the
 * purchase is switched on (BuildConfig.PREMIUM_PURCHASE, SRV-8A), otherwise only for an ACTIVE Miff+ account whose status was read when
 * the screen opened. When it is null (and in the restricted list) there is no line and no price.
 *
 * The banner ([banner]) is given ONLY by the full Settings route, once the plan is confirmed by the server and the person has no Miff+ (see `MiffPlusBannerRules`); null in every other case
 * and always in the restricted list: nothing is drawn, nothing is reserved.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenMyInfo: (() -> Unit)?,
    onOpenAccount: () -> Unit,
    onOpenLanguage: (() -> Unit)?,
    onOpenPrivacy: () -> Unit,
    /** "À propos et aide" (decision Q1 of the PM, 2026-11-13): the LAST line of the list, in the full Settings AND in the restricted ones. */
    onOpenAbout: () -> Unit,
    /** NOTIF-2A: Settings > Notifications. Null in the RESTRICTED list of a person with no Miff (nothing to notify without a Miff): the row is not drawn. */
    onOpenNotifications: (() -> Unit)? = null,
    onOpenSubscription: (() -> Unit)? = null,
    /** The Miff+ banner, above the first row (null = none). Never given in the restricted list. */
    banner: MiffPlusBannerEntry? = null,
) {
    SettingsScaffold(title = stringResource(R.string.settings_title), onBack = onBack) {
        // The FIRST element of the scrolling content (SET-BANNER, decision of the PM of 2026-12-02), above the first row: nothing is drawn, and no room is kept, when there is no banner.
        MiffPlusBannerSlot(banner)
        if (onOpenMyInfo != null) {
            SettingsRow(
                icon = R.drawable.ic_edit,
                title = stringResource(R.string.settings_my_info_title),
                subtitle = stringResource(R.string.settings_my_info_subtitle),
                onClick = onOpenMyInfo,
            )
        }
        SettingsRow(
            icon = R.drawable.ic_person,
            title = stringResource(R.string.settings_account_title),
            subtitle = stringResource(R.string.settings_account_subtitle),
            onClick = onOpenAccount,
        )
        if (onOpenLanguage != null) {
            SettingsRow(
                icon = R.drawable.ic_flag,
                title = stringResource(R.string.settings_language_title),
                subtitle = stringResource(R.string.settings_language_subtitle),
                onClick = onOpenLanguage,
            )
        }
        if (onOpenNotifications != null) {
            SettingsRow(
                icon = R.drawable.ic_bell,
                title = stringResource(R.string.notif_settings_title),
                subtitle = stringResource(R.string.notif_settings_subtitle),
                onClick = onOpenNotifications,
            )
        }
        SettingsRow(
            icon = R.drawable.ic_lock,
            title = stringResource(R.string.settings_privacy_title),
            subtitle = stringResource(R.string.settings_privacy_subtitle),
            onClick = onOpenPrivacy,
        )
        if (onOpenSubscription != null) {
            SettingsRow(
                icon = R.drawable.ic_add,
                title = stringResource(R.string.settings_subscription_title),
                subtitle = stringResource(R.string.settings_subscription_subtitle),
                onClick = onOpenSubscription,
            )
        }
        // Test builds only (debug): the way to the diagnostic screen (PM, 2026-11-12). Nothing is drawn in the release build.
        InternalDestinations.SettingsEntry { title, subtitle, onClick ->
            SettingsRow(icon = R.drawable.ic_settings, title = title, subtitle = subtitle, onClick = onClick)
        }
        // The LAST line, even in the test builds that have the diagnostic line above (ticket reglages-a-propos.md, criterion AP1); the banner is at the TOP of the screen, not here.
        SettingsRow(
            icon = R.drawable.ic_loc_info,
            title = stringResource(R.string.about_title),
            subtitle = stringResource(R.string.about_row_subtitle),
            onClick = onOpenAbout,
        )
    }
}

/**
 * Settings > Langue (mockup "reglages -5", ticket ONB-3a, criterion A9; the six languages of ticket I18N-4L, criterion 10). One row per language of
 * [AppLanguage] (the registry), then "Langue du téléphone"; each name is written in its own language so that it can be found whatever language
 * the app is in. A tap applies the choice at once: there is no "Enregistrer" button (decision Q4).
 */
@Composable
fun LanguageScreen(
    selected: AppLanguage,
    onBack: () -> Unit,
    onSelect: (AppLanguage) -> Unit,
    // Only the languages whose texts are in this build (a language not translated yet would show English under its own name): the others appear by themselves.
    languages: List<AppLanguage> = AppLanguage.offered(ProvidedLanguages.tags),
) {
    SettingsScaffold(title = stringResource(R.string.settings_language_title), onBack = onBack) {
        Column(modifier = Modifier.selectableGroup()) {
            languages.forEach { language ->
                // Each name is written in its own language and never translated (`translatable="false"`).
                LanguageRow(
                    label =
                        stringResource(
                            when (language) {
                                AppLanguage.GERMAN -> R.string.settings_language_german
                                AppLanguage.ENGLISH -> R.string.settings_language_english
                                AppLanguage.SPANISH -> R.string.settings_language_spanish
                                AppLanguage.FRENCH -> R.string.settings_language_french
                                AppLanguage.ITALIAN -> R.string.settings_language_italian
                                AppLanguage.PORTUGUESE -> R.string.settings_language_portuguese
                                AppLanguage.SYSTEM -> R.string.settings_language_system
                            },
                        ),
                    selected = language == selected,
                    onClick = { onSelect(language) },
                )
            }
        }
    }
}

@Composable
private fun LanguageRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = Spacing.minTouchTarget + Spacing.s)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = if (selected) textBodyBold16 else textBodyRegular,
            color = if (selected) colorTextForm else colorTextDescription,
            modifier = Modifier.weight(1f),
        )
        // The row is the control (one element for the screen reader): the radio button only draws the state.
        RadioButton(
            selected = selected,
            onClick = null,
            colors =
                RadioButtonDefaults.colors(
                    selectedColor = colorActionPrimary,
                    unselectedColor = colorBorderStrong,
                ),
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}
