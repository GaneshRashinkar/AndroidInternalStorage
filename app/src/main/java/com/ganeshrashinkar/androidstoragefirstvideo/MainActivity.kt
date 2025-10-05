package com.ganeshrashinkar.androidstoragefirstvideo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import com.ganeshrashinkar.androidstoragefirstvideo.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

class MainActivity : AppCompatActivity() {
    lateinit var mBinding: ActivityMainBinding
    lateinit var internalStoragePhotoAdapter: InternalStoragePhotoAdapter
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mBinding= ActivityMainBinding.inflate(layoutInflater)
        setContentView(mBinding.root)
        internalStoragePhotoAdapter= InternalStoragePhotoAdapter{
            val isDeleted=deletePhotoFromExternalStorage(it.name)
            if(isDeleted){
                loadPhotosFromInternalStorageToRecyclerView()
                Toast.makeText(this, "Photo Deleted Successfully", Toast.LENGTH_SHORT).show()
            }
            else{
                Toast.makeText(this, "Failed to delete photo", Toast.LENGTH_SHORT).show()
            }
        }

        val takePhoto=registerForActivityResult(ActivityResultContracts.TakePicturePreview()){
            val isPrivate=mBinding.switchPrivate.isChecked
            it?.let {
                bitmap->
                if(isPrivate) {
                    val isSaved=savePhotoToInternalStorage(UUID.randomUUID().toString(), bitmap)
                    if(isSaved){
                        loadPhotosFromInternalStorageToRecyclerView()
                        Toast.makeText(this, "Photo Saved Successfully", Toast.LENGTH_SHORT).show()
                    }
                    else{
                        Toast.makeText(this, "Failed to save photo", Toast.LENGTH_SHORT).show()
                    }
                }
            }

        }

        mBinding.btnTakePhoto.setOnClickListener {
            takePhoto.launch()
        }

        setupInternalStorageRecyclerView()
        loadPhotosFromInternalStorageToRecyclerView()
    }

    private fun setupInternalStorageRecyclerView()=mBinding.rvPrivatePhotos.apply {
        adapter=internalStoragePhotoAdapter
        layoutManager= StaggeredGridLayoutManager(3, RecyclerView.VERTICAL)

    }

    private fun loadPhotosFromInternalStorageToRecyclerView(){
        lifecycleScope.launch {
            val photos=loadPhotosFromInternalStorage()
            internalStoragePhotoAdapter.submitList(photos)
        }
    }

    private fun deletePhotoFromExternalStorage(filename: String):Boolean{
        try {
            deleteFile(filename)
            return true
        }
        catch (e: IOException){
            e.printStackTrace()
            return false
        }
    }

    private suspend fun loadPhotosFromInternalStorage():List<InternalStoragePhoto>{
        return withContext(Dispatchers.IO){
            val files=filesDir.listFiles()
            files?.filter { it.canRead() && it.isFile && it.name.endsWith(".jpg") }?.map{
                val bytes=it.readBytes()
                val bmp= BitmapFactory.decodeByteArray(bytes,0,bytes.size)
                InternalStoragePhoto(it.name,bmp)
            }?:listOf()
        }
    }

    private fun savePhotoToInternalStorage(filename:String,bmp: Bitmap): Boolean{
        return try{
          openFileOutput("$filename.jpg",MODE_PRIVATE).use {
              stream ->
              if(!bmp.compress(Bitmap.CompressFormat.JPEG,95,stream)){
                  throw IOException("Couldn't save bitmap")
              }
          }
            true
        }catch (e: IOException){
            e.printStackTrace()
            false
        }
    }
}