// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import de.eigenraum.erdentage.app.ErdentageViewModel
import de.eigenraum.erdentage.platform.launchTextShare
import de.eigenraum.erdentage.platform.launchCalendarHandoff
import de.eigenraum.erdentage.platform.ContactImportLogic
import de.eigenraum.erdentage.platform.ContactPersonDraft
import de.eigenraum.erdentage.platform.SelectedContact
import de.eigenraum.erdentage.platform.SelectedContactReader
import de.eigenraum.erdentage.platform.withGermanLocale
import de.eigenraum.erdentage.ui.BirthDatePicker
import de.eigenraum.erdentage.ui.ErdentageApp
import de.eigenraum.erdentage.ui.theme.ErdentageTheme
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var contactDraft by mutableStateOf<ContactPersonDraft?>(null)

    /** A picked contact without a usable birth date; the user is asked for it. */
    private var contactAwaitingDate by mutableStateOf<SelectedContact?>(null)
    private var timeChangeReceiverRegistered = false
    private val timeChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            viewModel.refreshNow()
        }
    }

    private val contactPicker = registerForActivityResult(
        ActivityResultContracts.PickContact(),
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            val selected = withContext(Dispatchers.IO) {
                SelectedContactReader(contentResolver).read(uri)
            }
            val today = LocalDate.now(ZoneId.systemDefault())
            val completeDate = ContactImportLogic.completeDate(selected.birthday, today)
            if (completeDate != null) {
                contactDraft = ContactPersonDraft(selected.name, completeDate)
            } else {
                contactAwaitingDate = selected
            }
        }
    }

    private val contactsPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        // The import goes on whatever the answer: without the permission the
        // picker still yields the name, and the user enters the date.
        openContactPicker()
    }

    private val viewModel: ErdentageViewModel by viewModels {
        ErdentageViewModel.Factory(
            (application as ErdentageApplication).container.peopleRepository,
        )
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withGermanLocale())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Only the name needs restoring: the picker keeps its own date.
        contactAwaitingDate = savedInstanceState?.getString(STATE_CONTACT_AWAITING_DATE)
            ?.let { name -> SelectedContact(name = name, birthday = null) }
        setContent {
            ErdentageTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val loadError by viewModel.loadError.collectAsStateWithLifecycle()
                if (loadError != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .safeDrawingPadding(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = getString(R.string.state_newer_schema),
                            modifier = Modifier.padding(32.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                } else if (state == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    )
                } else {
                    ErdentageApp(
                        state = requireNotNull(state),
                        onAddFirstPerson = viewModel::addFirstPerson,
                        onAddPerson = viewModel::addPerson,
                        onUpdatePerson = viewModel::updatePerson,
                        onDeletePerson = viewModel::deletePerson,
                        onMovePerson = viewModel::movePerson,
                        onPageSelected = viewModel::selectPage,
                        onCalendarHandoff = { action ->
                            if (launchCalendarHandoff(this@MainActivity, action.event)) {
                                viewModel.recordCalendarHandoff(
                                    personId = action.personId,
                                    milestoneKey = action.milestoneKey,
                                    visibleKeys = action.visibleKeys,
                                )
                            } else {
                                Toast.makeText(
                                    this@MainActivity,
                                    R.string.calendar_app_missing,
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        },
                        onTogetherCalendarHandoff = { action ->
                            if (launchCalendarHandoff(this@MainActivity, action.event)) {
                                viewModel.recordTogetherCalendarHandoff(
                                    key = action.addedKey,
                                    visibleKeys = action.visibleKeys,
                                )
                            } else {
                                Toast.makeText(
                                    this@MainActivity,
                                    R.string.calendar_app_missing,
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        },
                        onSetTogetherLimit = viewModel::setTogetherLimit,
                        contactDraft = contactDraft,
                        onPickContact = ::launchContactPicker,
                        onContactDraftConsumed = { contactDraft = null },
                        onShare = { text ->
                            if (!launchTextShare(
                                    context = this@MainActivity,
                                    text = text,
                                    chooserTitle = getString(R.string.share_chooser_title),
                                )
                            ) {
                                Toast.makeText(
                                    this@MainActivity,
                                    R.string.share_app_missing,
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        },
                    )
                }
                // After the app's own dialogs on purpose: windows stack in
                // the order they are shown, and "Personen verwalten" is
                // still open underneath.
                contactAwaitingDate?.let { contact ->
                    BirthDatePicker(
                        initialDate = ContactImportLogic.initialDate(
                            contact.birthday,
                            LocalDate.now(ZoneId.systemDefault()),
                        ),
                        onSelected = { date ->
                            contactDraft = ContactPersonDraft(name = contact.name, birthDate = date)
                        },
                        onDismiss = { contactAwaitingDate = null },
                        title = if (contact.name.isBlank()) {
                            getString(R.string.contact_birthday_prompt)
                        } else {
                            getString(R.string.contact_birthday_prompt_named, contact.name)
                        },
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onUiStarted()
        ContextCompat.registerReceiver(
            this,
            timeChangeReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_DATE_CHANGED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        timeChangeReceiverRegistered = true
    }

    override fun onStop() {
        if (timeChangeReceiverRegistered) {
            unregisterReceiver(timeChangeReceiver)
            timeChangeReceiverRegistered = false
        }
        viewModel.onUiStopped()
        super.onStop()
    }

    /**
     * The picker's temporary grant covers the chosen contact's name but not
     * its birthday, so the import asks for the contacts permission first.
     * Android stops showing the question after it was declined twice; the
     * launcher then answers at once and the picker opens directly.
     */
    private fun launchContactPicker() {
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            openContactPicker()
        } else {
            contactsPermission.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    private fun openContactPicker() {
        try {
            contactPicker.launch(null)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.contacts_app_missing, Toast.LENGTH_LONG).show()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        contactAwaitingDate?.let { outState.putString(STATE_CONTACT_AWAITING_DATE, it.name) }
    }

    private companion object {
        const val STATE_CONTACT_AWAITING_DATE = "contactAwaitingDate"
    }
}
