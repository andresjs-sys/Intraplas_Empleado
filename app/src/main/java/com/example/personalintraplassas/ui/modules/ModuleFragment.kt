package com.example.personalintraplassas.ui.modules

import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.setPadding
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import coil.load
import com.example.personalintraplassas.R
import com.example.personalintraplassas.databinding.FragmentModulePlaceholderBinding
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ModuleFragment : Fragment() {

    private var _binding: FragmentModulePlaceholderBinding? = null
    private val binding get() = _binding!!
    private var bikeArrivals = 0
    private var pendingFileView: TextView? = null

    private val documentPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = pendingFileView
        if (uri != null && target != null) {
            target.text = queryDisplayName(uri) ?: getString(R.string.request_file_selected)
        }
        pendingFileView = null
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentModulePlaceholderBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnModuleHome.setOnClickListener {
            val navController = findNavController()
            if (!navController.popBackStack(R.id.navigation_home, false)) {
                navController.navigate(R.id.navigation_home)
            }
        }
        when (requireArguments().getString(ARG_MODULE_KEY).orEmpty()) {
            KEY_CERTIFICATE, KEY_PAYSLIPS, KEY_DOCUMENTS -> renderPayrollAndDocuments()
            KEY_TRANSPORT -> renderTransportAllowance()
            KEY_BIKE -> renderBikeModule()
            KEY_EPP -> renderEppModule()
            KEY_UNIFORMS -> renderUniformModule()
            KEY_DISCOUNTS -> renderDiscountsModule()
            KEY_COMMITTEES -> renderCommitteesModule()
            KEY_PERSONAL_DATA -> renderPersonalDataModule()
            KEY_CONTENT -> renderContentModule()
            else -> addText(binding.moduleContent, R.string.module_unknown)
        }
    }

    private fun renderContentModule() {
        val title = arguments?.getString(ARG_MODULE_TITLE).orEmpty()
        val description = arguments?.getString(ARG_MODULE_DESCRIPTION).orEmpty()
        val imageUrl = arguments?.getString(ARG_MODULE_IMAGE_URL).orEmpty()
        if (title.isNotBlank()) {
            addText(binding.moduleContent, title, top = 8, size = 16, bold = true)
        }
        if (imageUrl.isNotBlank()) {
            val image = android.widget.ImageView(requireContext()).apply {
                scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                contentDescription = title
            }
            binding.moduleContent.addView(
                image,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(180),
                ).apply {
                    topMargin = dp(8)
                },
            )
            image.load(imageUrl)
        }
        if (description.isNotBlank()) {
            addText(binding.moduleContent, description, top = 8, size = 12)
        } else if (imageUrl.isBlank()) {
            addText(binding.moduleContent, R.string.module_content_empty_message, top = 8)
        }
    }

    private fun renderPayrollAndDocuments() {
        val payroll = addCard(R.string.module_payroll_title)
        addPayrollRow(payroll, R.string.module_payroll_second_fortnight, R.string.module_payroll_paid)
        addPayrollRow(payroll, R.string.module_payroll_first_fortnight, R.string.module_payroll_preview)

        val certificate = addCard(R.string.module_certificate_title)
        addText(certificate, R.string.module_certificate_description, top = 2)
        addButton(certificate, R.string.module_generate_certificate) {
            showCertificateDialog()
        }

        val documents = addCard(R.string.module_documents_title)
        addDocumentRow(documents, R.string.module_doc_contract)
        addDocumentRow(documents, R.string.module_doc_medical_exam)
        addDocumentRow(documents, R.string.module_doc_affiliations)
        addText(binding.moduleContent, R.string.module_demo_data_notice, top = 8, size = 10)
    }

    private fun addPayrollRow(parent: LinearLayout, periodRes: Int, statusRes: Int) {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val labels = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
        }
        addText(labels, periodRes, bold = true, size = 11)
        addText(labels, statusRes, top = 2, size = 10, color = R.color.nav_text_inactive)
        row.addView(labels, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addSmallButton(row, R.string.module_view) { showDemoMessage() }
        parent.addView(row, fieldParams(top = 5))
        addDivider(parent)
    }

    private fun addDocumentRow(parent: LinearLayout, nameRes: Int) {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        addText(row, R.string.module_document_icon, size = 11)
        addText(row, nameRes, start = 4, size = 10)
        addText(
            row,
            R.string.module_date_sample,
            start = 4,
            size = 10,
            color = R.color.nav_text_inactive,
            gravity = Gravity.END,
        )
        parent.addView(row, fieldParams(top = 5))
        addDivider(parent)
    }

    private fun showCertificateDialog() {
        val content = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), 0)
        }
        val addressedTo = EditText(requireContext()).apply {
            hint = getString(R.string.module_certificate_addressed_hint)
            textSize = 14f
            setSingleLine(true)
        }
        content.addView(fieldLabel(R.string.module_certificate_addressed_to))
        content.addView(addressedTo)
        val includeSalary = CheckBox(requireContext()).apply {
            text = getString(R.string.module_certificate_include_salary)
            isChecked = true
        }
        content.addView(includeSalary)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.module_generate_certificate_dialog)
            .setView(content)
            .setPositiveButton(R.string.module_generate) { _, _ -> showDemoMessage() }
            .setNegativeButton(R.string.module_close, null)
            .show()
    }

    private fun renderTransportAllowance() {
        val card = addCard(R.string.module_transport_title)
        addText(card, R.string.module_transport_description, size = 11)
        addDateField(card, R.string.module_date)
        val amount = createField(
            R.string.module_transport_value,
            getString(R.string.module_transport_value_hint),
            InputType.TYPE_CLASS_NUMBER,
        )
        card.addView(amount, fieldParams())
        addTextField(card, R.string.module_destination, R.string.module_destination_hint)
        addTextField(card, R.string.module_assignment, R.string.module_assignment_hint)
        addFilePicker(card, R.string.module_travel_support)
        addButton(card, R.string.module_submit_request) { showDemoMessage() }
        addText(card, R.string.module_transport_route, top = 8, size = 10)
        addText(binding.moduleContent, R.string.module_demo_data_notice, top = 8, size = 10)
    }

    private fun renderBikeModule() {
        val card = addCard(R.string.module_bike_title)
        addText(card, R.string.module_bike_description, size = 11)
        val progressRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        addText(progressRow, R.string.module_bike_semester, size = 11)
        addText(
            progressRow,
            getString(R.string.module_bike_progress, bikeArrivals),
            bold = true,
            size = 11,
            gravity = Gravity.END,
        )
        card.addView(progressRow, fieldParams(top = 10))
        val progress = ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 30
            this.progress = bikeArrivals
            progressTintList = ContextCompat.getColorStateList(requireContext(), R.color.header_background)
            progressBackgroundTintList =
                ContextCompat.getColorStateList(requireContext(), R.color.footer_divider)
        }
        card.addView(progress, fieldParams(top = 8, height = 8))
        addButton(card, R.string.module_bike_register) {
            if (bikeArrivals < 30) bikeArrivals++
            progress.progress = bikeArrivals
            progressRow.getChildAt(1).let {
                (it as TextView).text = getString(R.string.module_bike_progress, bikeArrivals)
            }
            showToast(getString(R.string.module_bike_checkin_demo))
            renderBikeRemaining(card)
        }
        renderBikeRemaining(card)

        val history = addCard(R.string.module_bike_history)
        if (bikeArrivals > 0) {
            addText(history, R.string.module_bike_checkin_sample, size = 11)
        } else {
            addText(history, R.string.module_no_recent_activity, size = 11)
        }
        addText(binding.moduleContent, R.string.module_demo_data_notice, top = 8, size = 10)
    }

    private fun renderBikeRemaining(card: LinearLayout) {
        card.findViewWithTag<TextView>(TAG_BIKE_REMAINING)?.let(card::removeView)
        val remaining = (30 - bikeArrivals).coerceAtLeast(0)
        val message = if (remaining == 0) {
            getString(R.string.module_bike_complete)
        } else {
            getString(R.string.module_bike_remaining, remaining)
        }
        val view = TextView(requireContext()).apply {
            tag = TAG_BIKE_REMAINING
            text = message
            textSize = 10f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.nav_text_inactive))
        }
        card.addView(view, fieldParams(top = 8))
    }

    private fun renderEppModule() {
        val form = addCard(R.string.module_epp_title)
        addDropdown(
            form,
            R.string.module_category,
            listOf(getString(R.string.module_epp_equipment), getString(R.string.module_epp_tools)),
        )
        addDropdown(
            form,
            R.string.module_item,
            listOf(
                getString(R.string.module_epp_gloves),
                getString(R.string.module_epp_glasses),
                getString(R.string.module_epp_hearing),
                getString(R.string.module_epp_boots),
                getString(R.string.module_epp_vest),
            ),
        )
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 2f
        }
        row.addView(
            createField(R.string.module_quantity, "1", InputType.TYPE_CLASS_NUMBER),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
        )
        row.addView(
            createDropdown(
                R.string.module_reason,
                listOf(
                    getString(R.string.module_reason_replacement),
                    getString(R.string.module_reason_loss),
                    getString(R.string.module_reason_new),
                ),
            ),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8)
            },
        )
        form.addView(row, fieldParams())
        addButton(form, R.string.module_submit_request) { showDemoMessage() }
        addText(form, R.string.module_epp_approval, top = 8, size = 10)

        val requests = addCard(R.string.module_my_requests)
        addText(requests, R.string.module_epp_sample_request, bold = true, size = 11)
        addStatus(requests, R.string.module_delivered)
        addText(requests, R.string.module_epp_sample_date, top = 4, size = 10)
        addText(binding.moduleContent, R.string.module_demo_data_notice, top = 8, size = 10)
    }

    private fun renderUniformModule() {
        val summary = addCard(R.string.module_uniform_title)
        addText(summary, R.string.module_uniform_entitlement, size = 11)
        addKeyValue(summary, R.string.module_sizes, R.string.module_uniform_sizes, editable = true)
        addKeyValue(summary, R.string.module_last_delivery, R.string.module_uniform_last_date)
        addKeyValue(summary, R.string.module_next_delivery, R.string.module_next_delivery_date)

        val form = addCard(R.string.module_size_or_damage)
        addDropdown(
            form,
            R.string.module_item,
            listOf(
                getString(R.string.module_uniform_shirt),
                getString(R.string.module_uniform_pants),
                getString(R.string.module_uniform_shoes),
            ),
        )
        addDropdown(
            form,
            R.string.module_reason,
            listOf(getString(R.string.module_size_change), getString(R.string.module_damaged)),
        )
        addButton(form, R.string.module_submit_uniform) { showDemoMessage() }

        val history = addCard(R.string.module_uniform_history)
        addText(history, R.string.module_uniform_history_entry, size = 11)
        addStatus(history, R.string.module_signed)
        addText(binding.moduleContent, R.string.module_demo_data_notice, top = 8, size = 10)
    }

    private fun renderDiscountsModule() {
        val card = addCard(R.string.module_active_deductions)
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        addText(row, R.string.module_deduction_item, bold = true, size = 11)
        addText(
            row,
            R.string.module_deduction_amount,
            bold = true,
            size = 11,
            gravity = Gravity.END,
        )
        card.addView(row, fieldParams(top = 8))
        addText(card, R.string.module_deduction_provider, size = 10)
        addText(card, R.string.module_deduction_status, size = 10)
        addDivider(card)
        addText(binding.moduleContent, R.string.module_demo_data_notice, top = 8, size = 10)
    }

    private fun renderCommitteesModule() {
        val tabs = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val content = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
        }
        val workplaceTab = addSmallButton(tabs, R.string.module_committee_workplace) {
            renderWorkplaceCommittee(content)
        }
        val harassmentTab = addSmallButton(tabs, R.string.module_committee_harassment) {
            renderHarassmentCommittee(content)
        }
        binding.moduleContent.addView(tabs, fieldParams())
        binding.moduleContent.addView(content, fieldParams(top = 4))
        workplaceTab.performClick()
        addText(binding.moduleContent, R.string.module_demo_data_notice, top = 8, size = 10)
    }

    private fun renderWorkplaceCommittee(content: LinearLayout) {
        content.removeAllViews()
        val info = addCard(content, R.string.module_committee_title)
        addText(info, R.string.module_committee_description, size = 11)
        addKeyValueText(info, R.string.module_committee_email, R.string.module_committee_email_value)
        addKeyValueText(info, R.string.module_meetings, R.string.module_meetings_value)

        val form = addCard(content, R.string.module_activate_committee)
        addText(form, R.string.module_committee_confidentiality, size = 10)
        addMultilineField(form, R.string.module_complaint_hint)
        val anonymous = CheckBox(requireContext()).apply {
            text = getString(R.string.module_send_anonymously)
            textSize = 11f
        }
        form.addView(anonymous, fieldParams(top = 4))
        addButton(form, R.string.module_submit_committee) { showDemoMessage() }
    }

    private fun renderHarassmentCommittee(content: LinearLayout) {
        content.removeAllViews()
        val card = addCard(content, R.string.module_harassment_cases)
        addText(card, R.string.module_harassment_description, size = 11)
        val header = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        addText(header, R.string.module_semester, bold = true, size = 9)
        addText(header, R.string.module_complaints, bold = true, size = 9, gravity = Gravity.CENTER)
        addText(header, R.string.module_sanctions, bold = true, size = 9, gravity = Gravity.END)
        card.addView(header, fieldParams(top = 10))
        addDivider(card)
        addStatRow(card, "2025-II", "1", "1")
        addStatRow(card, "2026-I", "2", "1")
        addStatRow(card, "2026-II", "0", "0")
        addText(card, R.string.module_harassment_update, top = 8, size = 10)
    }

    private fun addStatRow(parent: LinearLayout, semester: String, complaints: String, sanctions: String) {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, dp(8))
        }
        addText(row, semester, size = 11)
        addText(row, complaints, size = 11, gravity = Gravity.CENTER)
        addText(row, sanctions, size = 11, gravity = Gravity.END)
        parent.addView(row, fieldParams())
        addDivider(parent)
    }

    private fun renderPersonalDataModule() {
        val card = addCard(R.string.module_personal_data_title)
        addReadOnlyRow(card, R.string.module_id_number, "32.414.324")
        addReadOnlyRow(card, R.string.module_job_title, "Auxiliar de nómina")
        addReadOnlyRow(card, R.string.module_area, "Administración")
        addReadOnlyRow(card, R.string.module_contract, "Indefinido")
        addReadOnlyRow(card, R.string.module_health_fund, "Compensar / Colfondos")
        addTextField(card, R.string.module_phone, R.string.module_phone_sample)
        addTextField(card, R.string.module_email, R.string.module_email_sample)
        addTextField(card, R.string.module_address, R.string.module_address_sample)
        addTextField(card, R.string.module_emergency_contact, R.string.module_emergency_hint)
        addTextField(card, R.string.module_clothing_sizes, R.string.module_uniform_sizes)
        addButton(card, R.string.module_save_changes) { showDemoMessage() }
        addText(binding.moduleContent, R.string.module_demo_data_notice, top = 8, size = 10)
    }

    private fun addReadOnlyRow(parent: LinearLayout, labelRes: Int, value: String) {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        addText(row, labelRes, size = 11, color = R.color.nav_text_inactive)
        addText(row, value, size = 11)
        parent.addView(row, fieldParams(top = 4))
    }

    private fun addKeyValue(parent: LinearLayout, labelRes: Int, valueRes: Int, editable: Boolean = false) {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        addText(row, labelRes, size = 11, color = R.color.nav_text_inactive)
        addText(row, valueRes, bold = true, size = 11, gravity = Gravity.END)
        if (editable) {
            addText(row, R.string.module_change, start = 4, size = 10, color = R.color.nav_text_active)
            row.setOnClickListener { showDemoMessage() }
        }
        parent.addView(row, fieldParams(top = 6))
    }

    private fun addKeyValueText(parent: LinearLayout, labelRes: Int, valueRes: Int) {
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        addText(row, labelRes, size = 10, color = R.color.nav_text_inactive)
        addText(row, valueRes, bold = true, size = 10)
        parent.addView(row, fieldParams(top = 6))
    }

    private fun addTextField(parent: LinearLayout, labelRes: Int, hintRes: Int) {
        parent.addView(
            createField(labelRes, getString(hintRes), InputType.TYPE_CLASS_TEXT),
            fieldParams(),
        )
    }

    private fun addDateField(parent: LinearLayout, labelRes: Int) {
        val column = fieldColumn(labelRes)
        val input = TextInputEditText(requireContext()).apply {
            hint = getString(R.string.request_date_hint)
            inputType = InputType.TYPE_NULL
            isFocusable = false
            isClickable = true
            minHeight = dp(44)
            textSize = 12f
            setPadding(dp(10))
            setText(SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("es-CO")).format(Calendar.getInstance().time))
        }
        val inputLayout = createInputLayout().apply {
            endIconMode = TextInputLayout.END_ICON_CUSTOM
            setEndIconDrawable(android.R.drawable.ic_menu_my_calendar)
            setEndIconContentDescription(R.string.request_choose_date)
            addView(input)
        }
        val showPicker = {
            val today = Calendar.getInstance()
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    val date = Calendar.getInstance().apply { set(year, month, day) }
                    input.setText(
                        SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("es-CO"))
                            .format(date.time),
                    )
                },
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH),
            ).show()
        }
        input.setOnClickListener { showPicker() }
        inputLayout.setEndIconOnClickListener { showPicker() }
        column.addView(inputLayout)
        parent.addView(column, fieldParams())
    }

    private fun addMultilineField(parent: LinearLayout, hintRes: Int) {
        val input = TextInputEditText(requireContext()).apply {
            hint = getString(hintRes)
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 3
            textSize = 12f
        }
        val layout = createInputLayout().apply { addView(input) }
        parent.addView(layout, fieldParams())
    }

    private fun createField(
        labelRes: Int,
        hint: String,
        inputType: Int,
    ): LinearLayout {
        val column = fieldColumn(labelRes)
        val input = TextInputEditText(requireContext()).apply {
            this.hint = hint
            this.inputType = inputType
            minHeight = dp(44)
            textSize = 12f
            setPadding(dp(10))
        }
        column.addView(createInputLayout().apply { addView(input) })
        return column
    }

    private fun addDropdown(parent: LinearLayout, labelRes: Int, options: List<String>) {
        parent.addView(createDropdown(labelRes, options), fieldParams())
    }

    private fun createDropdown(labelRes: Int, options: List<String>): LinearLayout {
        val column = fieldColumn(labelRes)
        val dropdown = MaterialAutoCompleteTextView(requireContext()).apply {
            setAdapter(
                ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_list_item_1,
                    options,
                ),
            )
            if (options.isNotEmpty()) setText(options.first(), false)
            inputType = InputType.TYPE_NULL
            isClickable = true
            minHeight = dp(44)
            textSize = 12f
            setPadding(dp(10))
        }
        column.addView(
            createInputLayout().apply {
                endIconMode = TextInputLayout.END_ICON_DROPDOWN_MENU
                addView(dropdown)
            },
        )
        return column
    }

    private fun addFilePicker(parent: LinearLayout, labelRes: Int) {
        val column = fieldColumn(labelRes)
        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(2), dp(8), dp(2))
            background = outlinedBackground()
        }
        val fileName = TextView(requireContext()).apply {
            text = getString(R.string.request_no_file_selected)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.MIDDLE
            textSize = 11f
        }
        val button = addSmallButton(row, R.string.request_choose_file) {
            pendingFileView = fileName
            documentPicker.launch(arrayOf("*/*"))
        }
        button.minHeight = dp(34)
        row.addView(fileName, LinearLayout.LayoutParams(0, dp(36), 1f).apply {
            marginStart = dp(8)
        })
        column.addView(row, fieldParams())
        parent.addView(column, fieldParams())
    }

    private fun addStatus(parent: LinearLayout, textRes: Int) {
        val status = TextView(requireContext()).apply {
            text = getString(textRes)
            textSize = 9f
            setTextColor(Color.rgb(39, 130, 82))
            setPadding(dp(7), dp(3), dp(7), dp(3))
            background = GradientDrawable().apply {
                setColor(Color.rgb(225, 245, 235))
                cornerRadius = dp(10).toFloat()
            }
        }
        parent.addView(status, fieldParams(top = 6))
    }

    private fun addButton(parent: LinearLayout, textRes: Int, action: () -> Unit) {
        val button = MaterialButton(requireContext()).apply {
            text = getString(textRes)
            isAllCaps = false
            textSize = 12f
            minHeight = dp(40)
            setTextColor(Color.WHITE)
            backgroundTintList = ContextCompat.getColorStateList(
                requireContext(),
                R.color.header_background,
            )
            cornerRadius = dp(9)
            setOnClickListener { action() }
        }
        parent.addView(button, fieldParams(top = 10, height = 40))
    }

    private fun addSmallButton(
        parent: LinearLayout,
        textRes: Int,
        action: () -> Unit,
    ): MaterialButton {
        val button = MaterialButton(
            requireContext(),
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle,
        ).apply {
            text = getString(textRes)
            isAllCaps = false
            textSize = 10f
            minHeight = dp(32)
            setPadding(dp(8), 0, dp(8), 0)
            setOnClickListener { action() }
        }
        parent.addView(button)
        return button
    }

    private fun addText(
        parent: LinearLayout,
        textRes: Int,
        top: Int = 0,
        start: Int = 0,
        size: Int = 12,
        bold: Boolean = false,
        color: Int = R.color.nav_text_active,
        gravity: Int = Gravity.START,
    ): TextView = addText(
        parent,
        getString(textRes),
        top,
        start,
        size,
        bold,
        color,
        gravity,
    )

    private fun addText(
        parent: LinearLayout,
        text: String,
        top: Int = 0,
        start: Int = 0,
        size: Int = 12,
        bold: Boolean = false,
        color: Int = R.color.nav_text_active,
        gravity: Int = Gravity.START,
    ): TextView {
        val view = TextView(requireContext()).apply {
            this.text = text
            textSize = size.toFloat()
            this.gravity = gravity
            setTextColor(ContextCompat.getColor(requireContext(), color))
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
        parent.addView(
            view,
            LinearLayout.LayoutParams(
                if (parent.orientation == LinearLayout.HORIZONTAL) 0 else ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                if (parent.orientation == LinearLayout.HORIZONTAL) 1f else 0f,
            ).apply {
                topMargin = dp(top)
                marginStart = dp(start)
            },
        )
        return view
    }

    private fun fieldColumn(labelRes: Int): LinearLayout =
        LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            addView(fieldLabel(labelRes))
        }

    private fun fieldLabel(labelRes: Int): TextView =
        TextView(requireContext()).apply {
            text = getString(labelRes)
            textSize = 10f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(requireContext(), R.color.nav_text_active))
        }

    private fun createInputLayout() = TextInputLayout(requireContext()).apply {
        setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE)
        setBoxCornerRadii(dp(9).toFloat(), dp(9).toFloat(), dp(9).toFloat(), dp(9).toFloat())
        setBoxStrokeColor(ContextCompat.getColor(requireContext(), R.color.footer_divider))
        setHintEnabled(false)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(4)
        }
    }

    private fun addCard(titleRes: Int): LinearLayout = addCard(binding.moduleContent, titleRes)

    private fun addCard(parent: LinearLayout, titleRes: Int): LinearLayout {
        val card = MaterialCardView(requireContext()).apply {
            radius = dp(13).toFloat()
            cardElevation = 0f
            setCardBackgroundColor(Color.WHITE)
            strokeWidth = dp(1)
            setStrokeColor(ContextCompat.getColor(requireContext(), R.color.footer_divider))
        }
        val content = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12))
        }
        val title = TextView(requireContext()).apply {
            text = getString(titleRes)
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(requireContext(), R.color.nav_text_active))
        }
        content.addView(title)
        card.addView(content)
        parent.addView(card, fieldParams(top = 8))
        return content
    }

    private fun addDivider(parent: LinearLayout) {
        val divider = View(requireContext()).apply {
            setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.footer_divider))
        }
        parent.addView(divider, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(1),
        ).apply {
            topMargin = dp(4)
        })
    }

    private fun fieldParams(top: Int = 6, height: Int = ViewGroup.LayoutParams.WRAP_CONTENT) =
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            if (height == ViewGroup.LayoutParams.WRAP_CONTENT) height else dp(height),
        ).apply {
            topMargin = dp(top)
        }

    private fun outlinedBackground() = GradientDrawable().apply {
        setColor(Color.WHITE)
        cornerRadius = dp(9).toFloat()
        setStroke(dp(1), ContextCompat.getColor(requireContext(), R.color.footer_divider))
    }

    private fun queryDisplayName(uri: Uri): String? {
        val cursor = requireContext().contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            val column = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (column >= 0 && it.moveToFirst()) return it.getString(column)
        }
        return null
    }

    private fun showDemoMessage() {
        showToast(getString(R.string.module_demo_action))
    }

    private fun showToast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        pendingFileView = null
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_MODULE_TITLE = "moduleTitle"
        const val ARG_MODULE_KEY = "moduleKey"
        const val ARG_MODULE_DESCRIPTION = "moduleDescription"
        const val ARG_MODULE_IMAGE_URL = "moduleImageUrl"
        const val ARG_MODULE_CATALOG_KEY = "moduleCatalogKey"

        const val KEY_CONTENT = "content"
        const val KEY_CERTIFICATE = "certificate"
        const val KEY_PAYSLIPS = "payslips"
        const val KEY_DOCUMENTS = "documents"
        const val KEY_TRANSPORT = "transport"
        const val KEY_BIKE = "bike"
        const val KEY_EPP = "epp"
        const val KEY_UNIFORMS = "uniforms"
        const val KEY_DISCOUNTS = "discounts"
        const val KEY_COMMITTEES = "committees"
        const val KEY_PERSONAL_DATA = "personal_data"

        private const val TAG_BIKE_REMAINING = "bike_remaining"
    }
}
