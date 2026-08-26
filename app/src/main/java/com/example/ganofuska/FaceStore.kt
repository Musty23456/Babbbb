package com.example.ganofuska

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Wannan class din ke ajiye da karanta fuskokin da aka riga aka koya wa app din,
 * a matsayin fayil na JSON a cikin na'urar (babu bukatar intanet ko server).
 */
data class SavedFace(val name: String, val embedding: FloatArray)

class FaceStore(context: Context) {

    private val file = File(context.filesDir, "fuskoki.json")

    fun loadAll(): List<SavedFace> {
        if (!file.exists()) return emptyList()
        val text = file.readText()
        if (text.isBlank()) return emptyList()

        val result = mutableListOf<SavedFace>()
        val arr = JSONArray(text)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val name = obj.getString("name")
            val embArr = obj.getJSONArray("embedding")
            val embedding = FloatArray(embArr.length()) { j -> embArr.getDouble(j).toFloat() }
            result.add(SavedFace(name, embedding))
        }
        return result
    }

    fun saveFace(name: String, embedding: FloatArray) {
        val all = loadAll().toMutableList()
        all.add(SavedFace(name, embedding))

        val arr = JSONArray()
        for (face in all) {
            val obj = JSONObject()
            obj.put("name", face.name)
            val embArr = JSONArray()
            face.embedding.forEach { embArr.put(it.toDouble()) }
            obj.put("embedding", embArr)
            arr.put(obj)
        }
        file.writeText(arr.toString())
    }

    fun clearAll() {
        if (file.exists()) file.delete()
    }
}
