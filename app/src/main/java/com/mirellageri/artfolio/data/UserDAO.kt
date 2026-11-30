package com.mirellageri.artfolio.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.mirellageri.artfolio.utils.DatabaseManager

class UserDAO(val context: Context) {
    lateinit var db: SQLiteDatabase
    fun openDB(){
        db = DatabaseManager(context).writableDatabase
    }
    fun closeDB(){
        db.close()
    }
    fun checkUserCredential(userName : String,password :String): Boolean{
        openDB()
        var isValid = false
        val selection = "${User.COLUMN_USER_NAME} = ? AND ${User.COLUMN_PASSWORD} = ?"
        val selectionArgs = arrayOf(userName, password)
        try {
            val cursor = db.query(
                User.TABLE_NAME,   // The table to query
                null,             // The array of columns to return (pass null to get all)
                selection,              // The columns for the WHERE clause
                selectionArgs,          // The values for the WHERE clause
                null,                   // don't group the rows
                null,                   // don't filter by row groups
                null               // The sort order
            )
            if (cursor.moveToNext()) {
                isValid = true
            }
            cursor.close()
        }catch (e: Exception){
            Log.e("DATABASE", e.localizedMessage,e)
        }finally {
            closeDB()
        }
        return isValid
    }
    private fun readFromCursor(cursor: Cursor): User {
        val id = cursor.getInt(cursor.getColumnIndexOrThrow(User.COLUMN_ID))
        val name = cursor.getString(cursor.getColumnIndexOrThrow(User.COLUMN_USER_NAME))
        val password = cursor.getString(cursor.getColumnIndexOrThrow(User.COLUMN_PASSWORD))
        val email = cursor.getString(cursor.getColumnIndexOrThrow(User.COLUMN_EMAIL))
        return User(id, name,password,email)
    }
    fun find(id: Int): User? {
        var user: User? = null
        val projection = arrayOf(User.COLUMN_ID, User.COLUMN_USER_NAME,User.COLUMN_PASSWORD, User.COLUMN_EMAIL)
        val selection = "${User.COLUMN_ID} = ?"
        val selectionArgs = arrayOf(id.toString())
        val sortOrder = null

        try {
            openDB()
            val cursor = db.query(
                User.TABLE_NAME,
                projection,
                selection,
                selectionArgs,
                null,
                null,
                sortOrder
            )
            if (cursor.moveToNext()) {
                user = readFromCursor(cursor)
            }
            cursor.close()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            closeDB()
        }
        return user
    }
}