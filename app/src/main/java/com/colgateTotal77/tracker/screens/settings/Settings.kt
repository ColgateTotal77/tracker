package com.colgateTotal77.tracker.screens.settings

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.enums.Language
import com.colgateTotal77.tracker.core.ui.CustomButton
import com.colgateTotal77.tracker.core.ui.CustomIconButton
import com.colgateTotal77.tracker.core.ui.Dropdown
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import com.colgateTotal77.tracker.core.ui.theme.ThemeMode
import android.provider.Settings as AndroidSettings

@Composable
fun Settings(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    BackHandler(onBack = onBack)

    val dimensions = LocalDimensions.current
    val resources = LocalResources.current
    val ctx = LocalContext.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(dimensions.screenPadding),
        verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimensions.spacingSmall),
        ) {
            CustomIconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.tab_overview),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Text(stringResource(R.string.tab_settings), style = MaterialTheme.typography.titleLarge)
        }

        settings?.let { settings ->
            Dropdown(
                items = Language.entries,
                selected = settings.language,
                onSelect = { language ->
                    language?.let {
                        viewModel.updateSettings(settings.copy(language = it))
                        viewModel.applyLanguage(it)
                    }
                },
                itemText = { resources.getString(it.labelRes) },
                itemName = stringResource(R.string.language),
                modifier = Modifier.fillMaxWidth(),
                enableResetButton = false
            )

            Dropdown(
                items = ThemeMode.entries,
                selected = settings.theme,
                onSelect = { theme ->
                    theme?.let {
                        viewModel.updateSettings(settings.copy(theme = it))
                    }
                },
                itemText = { resources.getString(it.themeRes) },
                itemName = stringResource(R.string.theme),
                modifier = Modifier.fillMaxWidth(),
                enableResetButton = false
            )
        }

        CustomButton(
            onClick = {
                ctx.startActivity(
                    Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            },
            buttonText = "Notification access"
        )
    }
}

