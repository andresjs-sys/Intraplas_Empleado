package com.example.personalintraplassas.ui.turnos

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.personalintraplassas.R
import com.example.personalintraplassas.data.local.SessionManager
import com.example.personalintraplassas.data.remote.RetrofitClient
import com.example.personalintraplassas.databinding.FragmentTurnosBinding
import com.example.personalintraplassas.databinding.ItemTurnoDiaBinding

class TurnosFragment : Fragment() {

    private var _binding: FragmentTurnosBinding? = null
    private val binding get() = _binding!!
    private lateinit var turnosViewModel: TurnosViewModel
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentTurnosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())
        turnosViewModel = ViewModelProvider(
            requireActivity(),
            TurnosViewModelFactory(RetrofitClient.getTurnosApiService(requireContext())),
        )[TurnosViewModel::class.java]

        binding.btnRetryTurnos.setOnClickListener {
            turnosViewModel.loadWeek(sessionManager.getUserId().orEmpty(), forceRefresh = true)
        }
        turnosViewModel.uiState.observe(viewLifecycleOwner, ::renderTurnos)
        turnosViewModel.loadWeek(sessionManager.getUserId().orEmpty())
    }

    private fun renderTurnos(state: TurnosUiState) {
        binding.progressTurnos.visibility = View.GONE
        binding.tvTurnosError.visibility = View.GONE
        binding.btnRetryTurnos.visibility = View.GONE
        binding.turnosDaysContainer.visibility = View.GONE

        when (state) {
            TurnosUiState.Loading -> binding.progressTurnos.visibility = View.VISIBLE
            is TurnosUiState.Error -> {
                binding.tvTurnosError.text = state.message
                binding.tvTurnosError.visibility = View.VISIBLE
                binding.btnRetryTurnos.visibility = View.VISIBLE
            }
            is TurnosUiState.Content -> {
                val start = formatTurnoDate(state.schedule.semanaInicio)
                val end = formatTurnoDate(state.schedule.semanaFin)
                binding.tvWeekRange.text = if (start != null && end != null) {
                    getString(R.string.turnos_week_range, start, end)
                } else {
                    getString(R.string.title_turnos)
                }

                binding.turnosDaysContainer.removeAllViews()
                if (state.schedule.dias.isEmpty()) {
                    binding.tvTurnosError.setText(R.string.turnos_empty)
                    binding.tvTurnosError.visibility = View.VISIBLE
                    return
                }
                state.schedule.dias.forEach { day ->
                    val dayBinding = ItemTurnoDiaBinding.inflate(
                        layoutInflater,
                        binding.turnosDaysContainer,
                        false,
                    )
                    bindTurnoDia(requireContext(), dayBinding, day)
                    binding.turnosDaysContainer.addView(dayBinding.root)
                }
                binding.turnosDaysContainer.visibility = View.VISIBLE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
