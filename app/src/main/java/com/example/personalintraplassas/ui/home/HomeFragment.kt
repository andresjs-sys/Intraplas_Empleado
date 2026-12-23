package com.example.personalintraplassas.ui.home

import android.os.Bundle
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import coil.load
import com.example.personalintraplassas.R
import com.example.personalintraplassas.data.local.SessionManager
import com.example.personalintraplassas.data.remote.ModuleCatalogItem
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
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class HomeFragment : Fragment() {

    private data class HomeModule(
        val key: String,
        val title: String,
        val icon: String,
        val handler: String,
        val description: String = "",
        val color: String = "#FFFFFF",
        val imageUrl: String? = null,
    )

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var turnosViewModel: TurnosViewModel
    private lateinit var sessionManager: SessionManager
    private var moduleCatalogCall: Call<List<ModuleCatalogItem>>? = null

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
        binding.btnRetryModuleCatalog.setOnClickListener { loadModuleCatalog() }
        loadModuleCatalog()
        binding.btnRetryNextShift.setOnClickListener {
            turnosViewModel.loadWeek(sessionManager.getUserId().orEmpty(), forceRefresh = true)
        }

        turnosViewModel.uiState.observe(viewLifecycleOwner, ::renderTurnos)
        turnosViewModel.loadWeek(sessionManager.getUserId().orEmpty())
    }

    private fun loadModuleCatalog() {
        renderModules(defaultModules())
        binding.tvModuleCatalogStatus.text = getString(R.string.home_module_catalog_loading)
        binding.tvModuleCatalogStatus.visibility = View.VISIBLE
        binding.btnRetryModuleCatalog.visibility = View.GONE

        moduleCatalogCall?.cancel()
        val call = RetrofitClient.getModuleCatalogApiService(requireContext()).getModules()
        moduleCatalogCall = call
        call.enqueue(object : Callback<List<ModuleCatalogItem>> {
            override fun onResponse(
                call: Call<List<ModuleCatalogItem>>,
                response: Response<List<ModuleCatalogItem>>,
            ) {
                if (_binding == null || call.isCanceled) return
                if (response.isSuccessful) {
                    val catalog = response.body()
                    if (catalog != null) {
                        renderModules(catalog.map { item ->
                            HomeModule(
                                key = item.key,
                                title = item.title,
                                icon = item.icon.ifBlank { "📌" },
                                handler = item.handler,
                                description = item.description,
                                color = item.color,
                                imageUrl = item.imageUrl,
                            )
                        })
                        binding.tvModuleCatalogStatus.visibility =
                            if (catalog.isEmpty()) View.VISIBLE else View.GONE
                        if (catalog.isEmpty()) {
                            binding.tvModuleCatalogStatus.setText(
                                R.string.home_module_catalog_empty,
                            )
                        }
                        binding.btnRetryModuleCatalog.visibility = View.GONE
                        return
                    }
                }

                val statusCode = response.code()
                android.util.Log.w(TAG, "Module catalog request failed with HTTP $statusCode")
                val message = when (statusCode) {
                    400 -> R.string.home_module_catalog_disallowed_host
                    else -> R.string.home_module_catalog_http_error
                }
                showModuleCatalogFallback(message, statusCode)
            }

            override fun onFailure(call: Call<List<ModuleCatalogItem>>, error: Throwable) {
                if (_binding == null || call.isCanceled) return
                android.util.Log.w(TAG, "Could not load module catalog", error)
                showModuleCatalogFallback()
            }
        })
    }

    private fun showModuleCatalogFallback(
        messageRes: Int = R.string.home_module_catalog_error,
        statusCode: Int? = null,
    ) {
        if (statusCode == null) {
            binding.tvModuleCatalogStatus.setText(messageRes)
        } else {
            binding.tvModuleCatalogStatus.text = getString(messageRes, statusCode)
        }
        binding.tvModuleCatalogStatus.visibility = View.VISIBLE
        binding.btnRetryModuleCatalog.visibility = View.VISIBLE
    }

    private fun defaultModules() = listOf(
        HomeModule("vacaciones", getString(R.string.module_vacaciones), "🏖️", "vacations", color = "#E6F4EA"),
        HomeModule("permiso", getString(R.string.module_permiso), "⏱️", "paid_leave", color = "#EAF2FF"),
        HomeModule("incapacidad", getString(R.string.module_incapacidad), "🩺", "disability", color = "#FDECEC"),
        HomeModule("cesantias", getString(R.string.module_cesantias), "🏠", "severance", color = "#FFF4E5"),
        HomeModule("certificado", getString(R.string.module_certificado), "📜", ModuleFragment.KEY_CERTIFICATE, color = "#F4ECFF"),
        HomeModule("desprendible", getString(R.string.module_desprendible), "💵", ModuleFragment.KEY_PAYSLIPS, color = "#E8F7F1"),
        HomeModule("aux-encargo", getString(R.string.module_aux_encargo), "🚌", ModuleFragment.KEY_TRANSPORT, color = "#EAF2FF"),
        HomeModule("mi-bici", getString(R.string.module_mi_bici), "🚲", ModuleFragment.KEY_BIKE, color = "#E6F4EA"),
        HomeModule("epp-elementos", getString(R.string.module_epp_y_elementos), "🧤", ModuleFragment.KEY_EPP, color = "#FFF4E5"),
        HomeModule("dotacion", getString(R.string.module_dotacion), "🛍️", ModuleFragment.KEY_UNIFORMS, color = "#F4ECFF"),
        HomeModule("mis-descuentos", getString(R.string.module_mis_descuentos), "📉", ModuleFragment.KEY_DISCOUNTS, color = "#EAF2FF"),
        HomeModule("comites", getString(R.string.module_comites), "🛡️", ModuleFragment.KEY_COMMITTEES, color = "#E8F7F1"),
        HomeModule("mis-datos", getString(R.string.module_mis_datos), "🪪", ModuleFragment.KEY_PERSONAL_DATA, color = "#FFF4E5"),
        HomeModule("documentos", getString(R.string.module_documentos), "📁", ModuleFragment.KEY_DOCUMENTS, color = "#EAF2FF"),
        HomeModule("comunicados", getString(R.string.module_comunicados), "📣", ModuleFragment.KEY_CONTENT, color = "#FFF4E5"),
    )

    private fun renderModules(modules: List<HomeModule>) {
        binding.homeModuleGrid.removeAllViews()
        modules.forEach { module ->
            val moduleBinding = ItemHomeModuleBinding.inflate(
                layoutInflater,
                binding.homeModuleGrid,
                false,
            )
            moduleBinding.tvModuleTitle.text = module.title
            parseModuleColor(module.color)?.let(moduleBinding.root::setCardBackgroundColor)
            if (module.imageUrl.isNullOrBlank()) {
                moduleBinding.tvModuleIcon.text = module.icon
            } else {
                moduleBinding.tvModuleIcon.visibility = View.GONE
                moduleBinding.ivModuleImage.visibility = View.VISIBLE
                moduleBinding.ivModuleImage.load(module.imageUrl) {
                    listener(
                        onError = { _, _ ->
                            moduleBinding.ivModuleImage.visibility = View.GONE
                            moduleBinding.tvModuleIcon.visibility = View.VISIBLE
                        },
                    )
                }
            }
            moduleBinding.root.contentDescription = getString(
                R.string.home_open_module,
                module.title,
            )
            moduleBinding.root.setOnClickListener {
                val requestType = requestTypeForHandler(module.handler)
                if (requestType != null) {
                    findNavController().navigate(
                        R.id.navigation_solicitar,
                        bundleOf(SolicitarFragment.ARG_SELECTED_REQUEST_TYPE to requestType.key),
                    )
                } else {
                    navigateToModule(module)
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

    private fun requestTypeForHandler(handler: String): RequestType? = when (handler) {
        "vacations" -> RequestType.VACATIONS
        "paid_leave" -> RequestType.PAID_LEAVE
        "disability" -> RequestType.DISABILITY
        "severance" -> RequestType.SEVERANCE
        else -> null
    }

    private fun parseModuleColor(value: String): Int? {
        if (!value.matches(Regex("^#[0-9A-Fa-f]{6}$"))) return null
        return Color.parseColor(value)
    }

    private fun navigateToModule(module: HomeModule) {
        findNavController().navigate(
            R.id.navigation_module_placeholder,
            bundleOf(
                ModuleFragment.ARG_MODULE_TITLE to module.title,
                ModuleFragment.ARG_MODULE_KEY to module.handler,
                ModuleFragment.ARG_MODULE_DESCRIPTION to module.description,
                ModuleFragment.ARG_MODULE_IMAGE_URL to module.imageUrl,
                ModuleFragment.ARG_MODULE_CATALOG_KEY to module.key,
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
        moduleCatalogCall?.cancel()
        moduleCatalogCall = null
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "HomeFragment"
    }
}
