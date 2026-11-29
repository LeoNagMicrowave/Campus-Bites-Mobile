package com.campusbites.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import com.campusbites.app.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

class ImageStore(private val context: Context) {
    private val directory get() = File(context.filesDir,"food-images").apply { mkdirs() }
    fun file(reference: String): File {
        requireRule(Regex("[a-f0-9-]+\\.jpg").matches(reference),"Image unavailable.")
        return File(directory,reference)
    }
    suspend fun import(uri: Uri): String = withContext(Dispatchers.IO) {
        val bytes=context.contentResolver.openInputStream(uri)?.use { input ->
            val output=ByteArrayOutputStream()
            val buffer=ByteArray(8192)
            while(true) {
                val count=input.read(buffer)
                if(count<0) break
                requireRule(output.size()+count<=10*1024*1024,"Choose an image smaller than 10 MB.")
                output.write(buffer,0,count)
            }
            output.toByteArray()
        } ?: throw RuleViolation("That image cannot be opened. Choose another.")
        val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }
        BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
        requireRule(bounds.outMimeType in setOf("image/jpeg","image/png","image/webp") && bounds.outWidth>0 && bounds.outHeight>0,"Choose a readable JPEG, PNG or WebP image.")
        var sample=1
        while(maxOf(bounds.outWidth,bounds.outHeight)/sample>1600) sample*=2
        val bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply { inSampleSize=sample })
            ?: throw RuleViolation("This image could not be decoded.")
        val orientation=runCatching { bytes.inputStream().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION,1) } }.getOrDefault(1)
        val matrix=Matrix().apply {
            when(orientation) {
                2 -> setScale(-1f,1f)
                3 -> setRotate(180f)
                4 -> setScale(1f,-1f)
                5 -> { setRotate(90f); postScale(-1f,1f) }
                6 -> setRotate(90f)
                7 -> { setRotate(270f); postScale(-1f,1f) }
                8 -> setRotate(270f)
            }
        }
        val rotated=Bitmap.createBitmap(bitmap,0,0,bitmap.width,bitmap.height,matrix,true)
        val scale=minOf(1f,1600f/maxOf(rotated.width,rotated.height))
        val resized=Bitmap.createScaledBitmap(rotated,maxOf(1,(rotated.width*scale).toInt()),maxOf(1,(rotated.height*scale).toInt()),true)
        val ref=newId()+".jpg"
        val target=file(ref)
        try {
            target.outputStream().use { requireRule(resized.compress(Bitmap.CompressFormat.JPEG,88,it),"Could not save image.") }
        } catch(e: Exception) { target.delete(); throw e }
        finally {
            if(resized!==rotated) resized.recycle()
            if(rotated!==bitmap) rotated.recycle()
            bitmap.recycle()
        }
        ref
    }
}
