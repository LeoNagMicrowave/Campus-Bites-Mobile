package com.campusbites.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.campusbites.app.CampusApplication
import com.campusbites.app.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CampusViewModel @JvmOverloads constructor(app: Application, private val service: CampusService=(app as CampusApplication).service, private val database: com.campusbites.app.data.CampusDatabase=(app as CampusApplication).database): AndroidViewModel(app) {
    private val container=app as CampusApplication
    val session=service.session
    private val _world=MutableStateFlow(World())
    val world=_world.asStateFlow()
    private val _busy=MutableStateFlow(false)
    val busy=_busy.asStateFlow()
    private val _notice=MutableStateFlow<String?>(null)
    val notice=_notice.asStateFlow()
    init {
        viewModelScope.launch {
            session.collect {
                _world.value=World()
                refresh()
            }
        }
        viewModelScope.launch {
            database.invalidationTracker.createFlow("users","settings","sellers","applications","products","orders","events","conversations","messages","logs").collect { refresh() }
        }
    }
    private suspend fun refresh() {
        val generation=session.value
        try { val next=service.snapshot(); if(generation==session.value) _world.value=next }
        catch(e: Exception) {
            if(e is CancellationException) throw e
            _notice.value="Could not read local data. Retry or reopen the app."
        }
    }
    fun retry() { viewModelScope.launch { refresh() } }
    fun clearNotice() { _notice.value=null }
    private fun launchAction(message: String,operation: suspend ()->Unit,onSuccess: ()->Unit) {
        if(_busy.value) return
        _busy.value=true
        val generation=session.value
        viewModelScope.launch {
            try {
                operation()
                refresh()
                if(generation==session.value || generation==null) {
                    _notice.value=message
                    onSuccess()
                }
            } catch(e: Exception) {
                if(e is CancellationException) throw e
                if(generation==session.value || generation==null) _notice.value=when(e) {
                    is RuleViolation -> e.message
                    is java.io.IOException -> "Storage could not be accessed. Try again; your form is preserved."
                    else -> "Could not save changes. Refresh and try again."
                }
            } finally { _busy.value=false }
        }
    }
    fun action(message: String="Saved",onSuccess: ()->Unit={},operation: suspend CampusService.(Session)->Unit) {
        val s=session.value ?: return
        launchAction(message,{ service.operation(s) },onSuccess)
    }
    fun auth(message: String,onSuccess: ()->Unit={},operation: suspend CampusService.()->Unit) =
        launchAction(message,{ service.operation() },onSuccess)
    fun logout() {
        viewModelScope.launch {
            service.logout()
            _world.value=World()
            _notice.value=null
            refresh()
        }
    }
    fun importImage(uri: Uri,onSuccess: (String)->Unit) {
        val s=session.value ?: return
        launchAction("Photo ready",{
            val ref=container.images.import(uri)
            if(session.value==s) onSuccess(ref)
        },{})
    }
}
