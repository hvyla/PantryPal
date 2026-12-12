package com.example.pantrypall

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pantrypall.data.PantryItem
import com.example.pantrypall.databinding.ActivityItemDetailBinding
import com.example.pantrypall.util.DateUtils
import com.example.pantrypall.util.Format

/**
 * Second Activity. It receives a pantry item from MainActivity's Pantry page through Intent extras,
 * shows it, and sends a result back ("Use one") with setResult().
 */
class ItemDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val b = ActivityItemDetailBinding.inflate(layoutInflater)
        setContentView(b.root)
        // Same as MainActivity: add padding so nothing is hidden behind the status bar or navigation bar
        ViewCompat.setOnApplyWindowInsetsListener(b.detailRoot) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        // ---- data received from the first Activity
        // Each value is read with the same key it was sent with. The second value is the default if it is missing
        val id = intent.getLongExtra(EXTRA_ID, -1L)
        val name = intent.getStringExtra(EXTRA_NAME).orEmpty()
        val quantity = intent.getDoubleExtra(EXTRA_QUANTITY, 0.0)
        val unit = intent.getStringExtra(EXTRA_UNIT).orEmpty()
        val category = intent.getStringExtra(EXTRA_CATEGORY).orEmpty()
        val location = intent.getStringExtra(EXTRA_LOCATION).orEmpty()
        val expiresOn = intent.getLongExtra(EXTRA_EXPIRES_ON, NO_DATE)
        val minQuantity = intent.getDoubleExtra(EXTRA_MIN, 0.0)
        val notes = intent.getStringExtra(EXTRA_NOTES).orEmpty()

        // Show the item's details on screen
        b.detailName.text = name
        b.detailQuantity.text = "Quantity: ${Format.qty(quantity)} $unit"
        b.detailCategory.text = "Category: $category"
        b.detailLocation.text = "Stored in: $location"
        b.detailExpiry.text =
            "Expires: " + if (expiresOn == NO_DATE) "no expiration date" else DateUtils.display(expiresOn)
        b.detailMin.text = "Minimum quantity: ${Format.qty(minQuantity)} $unit"
        b.detailNotes.text = "Notes: " + notes.ifBlank { "none" }

        // ---- data sent back to the first Activity
        // "Use one" sends the item's id back with RESULT_OK. The Pantry page then lowers its quantity by one
        b.usedButton.setOnClickListener {
            setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_ID, id))
            finish()
        }
        // "Back" closes without a result, so nothing changes
        b.backButton.setOnClickListener { finish() }
    }

    companion object {
        // Keys for the Intent extras. Both Activities use these so the names always match
        const val EXTRA_ID = "item_id"
        const val EXTRA_NAME = "item_name"
        const val EXTRA_QUANTITY = "item_quantity"
        const val EXTRA_UNIT = "item_unit"
        const val EXTRA_CATEGORY = "item_category"
        const val EXTRA_LOCATION = "item_location"
        const val EXTRA_EXPIRES_ON = "item_expires_on"
        const val EXTRA_MIN = "item_min"
        const val EXTRA_NOTES = "item_notes"
        private const val NO_DATE = -1L // stands for "no expiry date", because an extra can't be null

        /** Builds the Intent that carries the item's data to this Activity. */
        fun intentFor(context: Context, item: PantryItem): Intent =
            Intent(context, ItemDetailActivity::class.java)
                .putExtra(EXTRA_ID, item.id)
                .putExtra(EXTRA_NAME, item.name)
                .putExtra(EXTRA_QUANTITY, item.quantity)
                .putExtra(EXTRA_UNIT, item.unit)
                .putExtra(EXTRA_CATEGORY, item.category)
                .putExtra(EXTRA_LOCATION, item.location)
                .putExtra(EXTRA_EXPIRES_ON, item.expiresOn ?: NO_DATE)
                .putExtra(EXTRA_MIN, item.minQuantity)
                .putExtra(EXTRA_NOTES, item.notes)
    }
}
