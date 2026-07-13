package com.consultanomesujo.prismgallery

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.util.Size
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : AppCompatActivity() {
    private lateinit var grid: GridView
    private val images = mutableListOf<Uri>()
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) loadImages() else showEmpty("Permissão necessária para exibir imagens") }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK) }
        root.addView(title(getString(R.string.app_name)))
        grid = GridView(this).apply { numColumns = 3; horizontalSpacing = dp(2); verticalSpacing = dp(2); stretchMode = GridView.STRETCH_COLUMN_WIDTH }
        root.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        attachAd(root)
        setContentView(root)
        grid.setOnItemClickListener { _, _, position, _ -> showImage(images[position]) }
        val p = if (android.os.Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE
        if (checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED) loadImages() else permission.launch(p)
    }

    private fun loadImages() {
        images.clear()
        val projection = arrayOf(MediaStore.Images.Media._ID)
        contentResolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, projection, null, null, "${MediaStore.Images.Media.DATE_ADDED} DESC")?.use { c ->
            val column = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            while (c.moveToNext() && images.size < 500) images += Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(column).toString())
        }
        grid.adapter = ImageAdapter()
        if (images.isEmpty()) showEmpty("Nenhuma imagem encontrada")
    }

    private fun showEmpty(message: String) { Toast.makeText(this, message, Toast.LENGTH_LONG).show() }

    private fun showImage(uri: Uri) {
        val image = ImageView(this).apply { adjustViewBounds = true; setImageURI(uri); setBackgroundColor(Color.BLACK) }
        androidx.appcompat.app.AlertDialog.Builder(this).setView(image).setPositiveButton("Fechar", null).show()
    }

    inner class ImageAdapter : BaseAdapter() {
        override fun getCount() = images.size
        override fun getItem(position: Int) = images[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val image = (convertView as? ImageView) ?: ImageView(this@MainActivity).apply { scaleType = ImageView.ScaleType.CENTER_CROP; layoutParams = AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(130)) }
            val uri = images[position]
            val bitmap: Bitmap? = runCatching {
                if (android.os.Build.VERSION.SDK_INT >= 29) contentResolver.loadThumbnail(uri, Size(320, 320), null)
                else MediaStore.Images.Thumbnails.getThumbnail(contentResolver, uri.lastPathSegment?.toLong() ?: 0L, MediaStore.Images.Thumbnails.MINI_KIND, null)
            }.getOrNull()
            image.setImageBitmap(bitmap)
            return image
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun title(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 24f
        setTextColor(Color.WHITE)
        setPadding(dp(16), dp(16), dp(16), dp(12))
        setBackgroundColor(Color.parseColor(getString(R.string.color_primary)))
    }

    private fun attachAd(root: LinearLayout) {
        val adView = AdView(this).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = getString(R.string.admob_banner_id)
        }
        root.addView(adView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER_HORIZONTAL })
        MobileAds.initialize(this) { adView.loadAd(AdRequest.Builder().build()) }
    }

}
