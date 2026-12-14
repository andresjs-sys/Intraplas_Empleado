package com.example.personalintraplassas.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.example.personalintraplassas.R
import com.example.personalintraplassas.data.local.SessionManager
import com.example.personalintraplassas.data.remote.RetrofitClient
import com.example.personalintraplassas.databinding.FragmentHomeBinding
import com.example.personalintraplassas.databinding.ItemHomeModuleBinding
import com.example.personalintraplassas.ui.modules.ModuleFragment
import com.example.personalintraplassas.ui.solicitar.RequestType
import com.example.personalintraplassas.ui.solicitar.SolicitarFragment
import com.example.personalintraplassas.ui.turnos.TurnosUiState
import com.example.personalintraplassas.ui.turnos.TurnosViewModel
import com.example.personalintraplassas.ui.turnos.TurnosViewModelFactory
import com.example.personalintraplassas.ui.turnos.formatTurnoDate
import com.example.personalintraplassas.ui.turnos.nextScheduledTurn

class HomeFragment : Fragment() {

    private data class HomeModule(
        val titleRes: Int,
        val icon: String,
        val requestType: RequestType? = null,
        val key: String = "",
    )

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var turnosViewModel: TurnosViewModel
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())
        turnosViewModel = ViewModelProvider(
            requireActivity(),
            TurnosViewModelFactory(RetrofitClient.getTurnosApiService(requireContext())),
        )[TurnosViewModel::class.java]

        binding.cardNextShift.setOnClickListener {
            findNavController().navigate(R.id.navigation_turnos)
        }
        setupModuleGrid()
        binding.btnRetryNextShift.setOnClickListener {
            turnosViewModel.loadWeek(sessionManager.getUserId().orEmpty(), forceRefresh = true)
        }

        turnosViewModel.uiState.observe(viewLifecycleOwner, ::renderTurnos)
        turnosViewModel.loadWeek(sessionManager.getUserId().orEmpty())
    }

    private fun setupModuleGrid() {
        val modules = listOf(
            HomeModule(R.string.module_vacaciones, "🏖️", RequestType.VACATIONS),
            HomeModule(R.string.module_permiso, "⏱️", RequestType.PAID_LEAVE),
            HomeModule(R.string.module_incapacidad, "🩺", RequestType.DISABILITY),
            HomeModule(R.string.module_cesantias, "🏠", RequestType.SEVERANCE),
            HomeModule(R.string.module_certificado, "📜", key = ModuleFragment.KEY_CERTIFICATE),
            HomeModule(R.string.module_desprendible, "💵", key = ModuleFragment.KEY_PAYSLIPS),
            HomeModule(R.string.module_aux_encargo, "🚌", key = ModuleFragment.KEY_TRANSPORT),
            HomeModule(R.string.module_mi_bici, "🚲", key = ModuleFragment.KEY_BIKE),
            HomeModule(R.string.module_epp_y_elementos, "🧤", key = ModuleFragment.KEY_EPP),
            HomeModule(R.string.module_dotacion, "🛍️", key = ModuleFragment.KEY_UNIFORMS),
            HomeModule(R.string.module_mis_descuentos, "📉", key = ModuleFragment.KEY_DISCOUNTS),
            HomeModule(R.string.module_comites, "🛡️", key = ModuleFragment.KEY_COMMITTEES),
            HomeModule(R.string.module_mis_datos, "🪪", key = ModuleFragment.KEY_PERSONAL_DATA),
            HomeModule(R.string.module_documentos, "📁", key = ModuleFragment.KEY_DOCUMENTS),
        )

        modules.forEach { module ->
            val moduleBinding = ItemHomeModuleBinding.inflate(
                layoutInflater,
                binding.homeModuleGrid,
                false,
            )
            moduleBinding.tvModuleIcon.text = module.icon
            moduleBinding.tvModuleTitle.setText(module.titleRes)
            moduleBinding.root.contentDescription = getString(
                R.string.home_open_module,
                getString(module.titleRes),
            )
            moduleBinding.root.setOnClickListener {
                val requestType = module.requestType
                if (requestType != null) {
                    findNavController().navigate(
                        R.id.navigation_solicitar,
                        bundleOf(SolicitarFragment.ARG_SELECTED_REQUEST_TYPE to requestType.key),
                    )
                } else {
                    navigateToModule(module.titleRes, module.key)
                }
            }

            val layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED),
                GridLayout.spec(GridLayout.UNDEFINED, 1f),
            ).apply {
                width = 0
                height = ViewGroup.LayoutParams.WRAP_CONTENT
            }
            binding.homeModuleGrid.addView(moduleBinding.root, layoutParams)
        }
    }

    private fun navigateToModule(titleRes: Int, moduleKey: String) {
        findNavController().navigate(
            R.id.navigation_module_placeholder,
            bundleOf(
                ModuleFragment.ARG_MODULE_TITLE to getString(titleRes),
                ModuleFragment.ARG_MODULE_KEY to moduleKey,
            ),
        )
    }

    private fun renderTurnos(state: TurnosUiState) {
        binding.progressNextShift.visibility = View.GONE
        binding.cardNextShift.visibility = View.GONE
        binding.tvNextShiftError.visibility = View.GONE
        binding.btnRetryNextShift.visibility = View.GONE
        binding.tvNoNextShift.visibility = View.GONE

        when (state) {
            TurnosUiState.Loading -> binding.progressNextShift.visibility = View.VISIBLE
            is TurnosUiState.Error -> {
                binding.tvNextShiftError.text = state.message
                binding.tvNextShiftError.visibility = View.VISIBLE
                binding.btnRetryNextShift.visibility = View.VISIBLE
            }
            is TurnosUiState.Content -> {
                val nextDay = state.schedule.nextScheduledTurn()
                if (nextDay == null) {
                    binding.tvNoNextShift.visibility = View.VISIBLE
                    return
                }

                val shift = nextDay.turno ?: return
                val date = formatTurnoDate(nextDay.fecha).orEmpty()
                val shortDayName = nextDay.diaNombre
                    ?.take(3)
                    ?.replaceFirstChar { it.uppercase() }
                binding.tvNextShiftDate.text = listOfNotNull(
                    shortDayName,
                    date,
                ).joinToString(" ")
                val shiftName = shift.nombreTurno
                    ?.takeIf { it.isNotBlank() }
                    ?: getString(R.string.shift_assigned)
                val start = shift.horaInicio?.take(5).orEmpty()
                val end = shift.horaFin?.take(5).orEmpty()
                val shiftHours = if (start.isNotEmpty() && end.isNotEmpty()) {
                    getString(R.string.shift_hours, start, end)
                } else {
                    getString(R.string.shift_hours_unavailable)
                }
                binding.tvNextShiftTime.text =
                    getString(R.string.home_next_shift_details, shiftName, shiftHours)
                binding.cardNextShift.visibility = View.VISIBLE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
