package com.mirellageri.artfolio.activities

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.mirellageri.artfolio.R
import com.mirellageri.artfolio.data.ProjectDAO
import com.mirellageri.artfolio.databinding.ActivityDetailBinding
import com.bumptech.glide.Glide
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class DetailActivity : AppCompatActivity() {
    lateinit var binding: ActivityDetailBinding
    lateinit var projectDAO: ProjectDAO
    var id = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        projectDAO = ProjectDAO(this)
        id = intent.getIntExtra("PROJECT_ID",id)

        binding.editButton.setOnClickListener {
            val intent = Intent(this, AddProjectActivity::class.java)
            intent.putExtra("PROJECT_ID", id)
            startActivity(intent)
        }
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        loadData(id)
    }

    override fun onResume() {
        super.onResume()
        loadData(id)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    private fun loadData(id:Int){
        val project = projectDAO.findById(id)!!
        supportActionBar?.title = project.title
        binding.titleTextView.text = project.title
        binding.categoryChip.text = project.category.name
        binding.descriptionTextView.text = project.description
        binding.startDateTextView.text = project.startDate
        if (project.endDate.isEmpty() ){
            binding.endDateTextView.text = getString(R.string.detail_without_data)
        }else{
            binding.endDateTextView.text = project.endDate
        }
        binding.toolsChip.text = project.tools
        if (project.imageUrl.startsWith("http")) {
            Glide.with(this)
                .load(project.imageUrl)
                .into(binding.projectImageView)
        } else {
            Glide.with(this)
                .load(File(project.imageUrl)) // Tu archivo copiado de la galería
                .into(binding.projectImageView)
        }
        binding.shareButton.setOnClickListener {
            val title = binding.titleTextView.text.toString()
            val description = binding.descriptionTextView.text.toString()
            val textComplete = "*$title*\n$description"
            val route = project.imageUrl
            shareProject(textComplete,route)
        }
    }
    private fun shareProject(textComplete: String, saveRoute: String?) {
        // 1. Si es un link web, capturamos la imagen en el HILO PRINCIPAL (UI Thread) antes de ir a segundo plano
        var bitmapCapturado: Bitmap? = null
        if (saveRoute != null && saveRoute.startsWith("http")) {
            val vistaImage = binding.projectImageView
            if (vistaImage.width > 0 && vistaImage.height > 0) {
                bitmapCapturado = Bitmap.createBitmap(
                    vistaImage.width,
                    vistaImage.height,
                    Bitmap.Config.ARGB_8888
                )
                val canvas = Canvas(bitmapCapturado)
                vistaImage.draw(canvas)
            }
        }

        // 2. Pasamos a un HILO SECUNDARIO (Dispatchers.IO) para guardar el archivo sin bloquear la pantalla
        CoroutineScope(Dispatchers.IO).launch {
            val cacheSource = File(cacheDir, "images")
            cacheSource.mkdirs()
            val temporalFile = File(cacheSource, "artfolio_share.jpg")
            var imageDone = false

            if (saveRoute != null && saveRoute.startsWith("/")) {
                val localFile = File(saveRoute)
                if (localFile.exists()) {
                    localFile.copyTo(temporalFile, overwrite = true)
                    imageDone = true
                }
            } else if (bitmapCapturado != null) {
                val stream = FileOutputStream(temporalFile)
                bitmapCapturado.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                stream.flush()
                stream.close()
                imageDone = true
            }

            // 3. Volvemos al HILO PRINCIPAL (Dispatchers.Main) para abrir WhatsApp / menú compartir
            CoroutineScope(Dispatchers.Main).launch {
            if (imageDone) {
                    val secureURI: Uri = FileProvider.getUriForFile(
                        this@DetailActivity, // ⚠️ Cambia 'DetalleActivity' por el nombre exacto de tu Activity
                        "com.mirellageri.artfolio.fileprovider",
                        temporalFile
                    )

                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/*"
                        putExtra(Intent.EXTRA_TEXT, textComplete)
                        putExtra(Intent.EXTRA_STREAM, secureURI)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }

                    startActivity(Intent.createChooser(shareIntent, "Compartir diseño con..."))
                } else {
                    val textLink = if (saveRoute?.startsWith("http") == true) {
                        "$textComplete\n\nVer imagen: $saveRoute"
                    } else {
                        textComplete
                    }
                    val intentOnlyText = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, textLink)
                    }
                    startActivity(Intent.createChooser(intentOnlyText, "Compartir diseño con..."))
                }
            }
        }
    }
}