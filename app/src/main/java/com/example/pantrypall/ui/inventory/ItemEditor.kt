package com.example.pantrypall.ui.inventory

import android.app.DatePickerDialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import androidx.appcompat.app.AlertDialog
import com.example.pantrypall.data.Options
import com.example.pantrypall.data.PantryItem
import com.example.pantrypall.databinding.DialogItemEditBinding
import com.example.pantrypall.util.DateUtils
import com.example.pantrypall.util.Format
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Add / edit dialog and delete confirmation, shared by the Dashboard, Pantry and Shopping pages. */
// An object (only one copy) because it only holds functions and no data
object ItemEditor {

    // Opens the add/edit dialog. existing = null means a new item, otherwise the item to edit.
    // onSave gets the finished item. The caller decides how to save it (usually vm.save)
    fun show(context: Context, existing: PantryItem?, onSave: (PantryItem) -> Unit) {
        val b = DialogItemEditBinding.inflate(LayoutInflater.from(context))

        // Small helper to fill a dropdown with options and pick the starting value
        fun dropdown(view: AutoCompleteTextView, options: List<String>, selected: String) {
            view.setAdapter(ArrayAdapter(context, android.R.layout.simple_dropdown_item_1line, options))
            view.setText(selected, false)
        }
        // Use the item's values when editing, or a default when adding
        dropdown(b.unitInput, Options.UNITS, existing?.unit ?: Options.UNITS.first())
        dropdown(b.categoryInput, Options.CATEGORIES, existing?.category ?: Options.CATEGORIES.last())
        dropdown(b.locationInput, Options.LOCATIONS, existing?.location ?: Options.LOCATIONS.first())

        // Fill in the text boxes the same way (empty or 1 for a new item)
        b.nameInput.setText(existing?.name.orEmpty())
        b.quantityInput.setText(Format.qty(existing?.quantity ?: 1.0))
        b.minInput.setText(Format.qty(existing?.minQuantity ?: 1.0))
        b.notesInput.setText(existing?.notes.orEmpty())

        // The expiry date is kept in this variable (null = no date) and shown in the date box
        var expires: Long? = existing?.expiresOn
        fun renderDate() { b.dateInput.setText(expires?.let { DateUtils.display(it) }.orEmpty()) }
        renderDate()

        // Opens a calendar. It starts on the current expiry date, or today if there is none
        val pickDate = {
            val ymd = DateUtils.ymd(expires ?: DateUtils.todayEpochDay())
            // DatePickerDialog counts months from 0 (January = 0), so we add or subtract 1
            DatePickerDialog(context, { _, y, m, d ->
                expires = DateUtils.epochDay(y, m + 1, d)
                renderDate()
            }, ymd[0], ymd[1] - 1, ymd[2]).show()
        }
        b.dateInput.setOnClickListener { pickDate() }
        b.clearDateButton.setOnClickListener { expires = null; renderDate() } // remove the expiry date

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(if (existing == null) "Add item" else "Edit item")
            .setView(b.root)
            .setPositiveButton("Save", null)   // set below so invalid input keeps the dialog open
            .setNegativeButton("Cancel", null)
            .create()

        // The Save button only exists once the dialog is shown, so its click listener is set here
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                // Read the inputs. parseNumber returns null if the text is not a number
                val name = b.nameInput.text.toString().trim()
                val qty = Format.parseNumber(b.quantityInput.text.toString())
                val minText = b.minInput.text.toString().trim()
                val min = if (minText.isEmpty()) 0.0 else Format.parseNumber(minText) // empty minimum counts as 0

                // Show an error under each wrong field (null clears an old error)
                b.nameLayout.error = if (name.isEmpty()) "Enter the item name" else null
                b.quantityLayout.error = if (qty == null || qty < 0) "Enter a number, 0 or more" else null
                b.minLayout.error = if (min == null || min < 0) "Enter a number, 0 or more" else null
                // If anything is wrong, stop here and keep the dialog open
                if (name.isEmpty() || qty == null || qty < 0 || min == null || min < 0) return@setOnClickListener

                // When editing, start from the existing item so its id and dates are kept.
                // When adding, start from a new item (the fields are filled in just below)
                val base = existing ?: PantryItem(
                    name = name, quantity = qty, unit = "", category = "", location = "",
                    expiresOn = null, minQuantity = min
                )
                // copy() makes a new item with the values from the dialog
                onSave(
                    base.copy(
                        name = name,
                        quantity = qty,
                        unit = b.unitInput.text.toString(),
                        category = b.categoryInput.text.toString(),
                        location = b.locationInput.text.toString(),
                        expiresOn = expires,
                        minQuantity = min,
                        notes = b.notesInput.text.toString()
                    )
                )
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    // Asks "are you sure?" before deleting. onConfirm only runs if the user taps Delete
    fun confirmDelete(context: Context, item: PantryItem, onConfirm: () -> Unit) {
        MaterialAlertDialogBuilder(context)
            .setTitle("Delete item?")
            .setMessage("Delete \"${item.name}\" from your pantry? This can't be undone.")
            .setPositiveButton("Delete") { _, _ -> onConfirm() }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
