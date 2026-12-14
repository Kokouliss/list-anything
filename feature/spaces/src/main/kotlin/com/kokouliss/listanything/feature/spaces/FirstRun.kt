package com.kokouliss.listanything.feature.spaces

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kokouliss.listanything.core.domain.model.ListKind
import com.kokouliss.listanything.core.domain.model.ListRef
import com.kokouliss.listanything.core.domain.repository.ItemRepository
import com.kokouliss.listanything.core.domain.repository.ListRepository
import com.kokouliss.listanything.core.domain.repository.SpaceRepository
import com.kokouliss.listanything.core.ui.PaperTone
import com.kokouliss.listanything.core.ui.component.ToggleRow
import com.kokouliss.listanything.core.ui.component.label
import com.kokouliss.listanything.core.ui.devicePrefs
import com.kokouliss.listanything.core.ui.label
import dagger.hilt.android.lifecycle.HiltViewModel
import ds.tokens.DsSpace
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

/** A list to make at the first run: its name, its kind and the items it starts with. */
internal data class StarterList(val name: String, val kind: ListKind, val items: List<String> = emptyList())

@HiltViewModel
internal class FirstRunViewModel @Inject constructor(
    private val spaceRepository: SpaceRepository,
    private val listRepository: ListRepository,
    private val itemRepository: ItemRepository,
) : ViewModel() {

    /** A first space named [spaceName] with [lists] in it. */
    fun start(spaceName: String, lists: List<StarterList>) {
        viewModelScope.launch {
            spaceRepository.createSpace(spaceName)
            // Creating hands back no id, so the new space and its lists are read back by name.
            val space = spaceRepository.observeSpaces().mapNotNull { spaces -> spaces.firstOrNull { it.name == spaceName } }.first()
            lists.forEach { listRepository.createList(space.id, it.name, it.kind.emoji, it.kind.features) }
            lists.filter { it.items.isNotEmpty() }.forEach { starter ->
                val list = listRepository.observeLists(space.id).mapNotNull { all -> all.firstOrNull { it.name == starter.name } }.first()
                starter.items.forEach { itemRepository.addItem(ListRef(space.id, list.id), it) }
            }
        }
    }
}

/**
 * The questions a new person gets once, before their first space: what they will list, the paper
 * they like and whether they want a list to try things on. Skipping leaves the empty page as it was.
 */
@Composable
internal fun FirstRunDialog(viewModel: FirstRunViewModel = hiltViewModel()) = FirstRunQuestions(onStart = viewModel::start)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FirstRunQuestions(onStart: (spaceName: String, lists: List<StarterList>) -> Unit) {
    val prefs = devicePrefs()
    var kinds by rememberSaveable { mutableStateOf(setOf(ListKind.SHOPPING, ListKind.TODO)) }
    var sample by rememberSaveable { mutableStateOf(true) }
    val spaceName = stringResource(R.string.feature_spaces_first_run_space)
    val sampleName = stringResource(R.string.feature_spaces_first_run_sample_name)
    val sampleItems = stringArrayResource(R.array.feature_spaces_first_run_sample_items).toList()
    val names = ListKind.entries.associateWith { stringResource(it.label()) }
    AlertDialog(
        onDismissRequest = { prefs.onboarded = true },
        title = { Text(stringResource(R.string.feature_spaces_first_run_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.feature_spaces_first_run_lists))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(DsSpace.space8)) {
                    // "Everything" is the kind a list has anyway; here it would only be a list without a name.
                    (ListKind.entries - ListKind.EVERYTHING).forEach { kind ->
                        FilterChip(
                            selected = kind in kinds,
                            onClick = { kinds = if (kind in kinds) kinds - kind else kinds + kind },
                            label = { Text("${kind.emoji} ${names.getValue(kind)}") },
                        )
                    }
                }
                Text(stringResource(R.string.feature_spaces_first_run_paper), Modifier.padding(top = DsSpace.space16))
                FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(DsSpace.space8)) {
                    PaperTone.entries.forEach { tone ->
                        FilterChip(
                            selected = tone == prefs.paperTone,
                            onClick = { prefs.paperTone = tone },
                            label = { Text(stringResource(tone.label())) },
                        )
                    }
                }
                Text(
                    stringResource(R.string.feature_spaces_first_run_later),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ToggleRow(
                    title = stringResource(R.string.feature_spaces_first_run_sample),
                    checked = sample,
                    onChange = { sample = it },
                    modifier = Modifier.padding(top = DsSpace.space8),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                prefs.onboarded = true
                val chosen = ListKind.entries.filter { it in kinds }.map { StarterList(names.getValue(it), it) }
                onStart(spaceName, chosen + listOfNotNull(StarterList(sampleName, ListKind.EVERYTHING, sampleItems).takeIf { sample }))
            }) { Text(stringResource(R.string.feature_spaces_first_run_start)) }
        },
        dismissButton = {
            TextButton(onClick = { prefs.onboarded = true }) { Text(stringResource(R.string.feature_spaces_first_run_skip)) }
        },
    )
}
