package com.example.prbot

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class PrAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile var isRunning = false
        @Volatile var completedTasks = 0
        const val maxTasks = 5
        @Volatile var lastAction = "Miandry"

        private var phase = "D2_IG_ICON"
        private var igFollowAttempts = 0

        fun resetFlowState() {
            phase = "D2_IG_ICON"
            igFollowAttempts = 0
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var lastRunMs = 0L

    private val loopRunnable = object : Runnable {
        override fun run() {
            if (isRunning) {
                val now = System.currentTimeMillis()
                if (now - lastRunMs >= 2200L) {
                    lastRunMs = now
                    tick()
                }
            }
            handler.postDelayed(this, 500L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        handler.removeCallbacks(loopRunnable)
        handler.post(loopRunnable)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isRunning || event == null) return
        val now = System.currentTimeMillis()
        if (now - lastRunMs >= 2200L) {
            lastRunMs = now
            tick()
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacks(loopRunnable)
        super.onDestroy()
    }

    private fun tick() {
        if (completedTasks >= maxTasks) {
            isRunning = false
            lastAction = "Vita $maxTasks/$maxTasks asa"
            return
        }

        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: ""

        if (pkg.contains("instagram", ignoreCase = true) || hasAnyText(root, listOf("suivre", "follow", "s'abonner"))) {
            val clickedFollow = clickNodeByKeywords(root, listOf("suivre", "follow", "s'abonner"))
            igFollowAttempts += 1
            if (clickedFollow) {
                lastAction = "Voatsindry Suivre"
                phase = "D8_VERIFY"
                igFollowAttempts = 0
                handler.postDelayed({
                    if (isRunning) performGlobalAction(GLOBAL_ACTION_BACK)
                }, 1500L)
            } else if (igFollowAttempts >= 3) {
                lastAction = "Miverina any PR.SOCIAL"
                phase = "D8_VERIFY"
                igFollowAttempts = 0
                performGlobalAction(GLOBAL_ACTION_BACK)
            } else {
                lastAction = "Mitady Suivre..."
            }
            return
        }

        if (phase == "D8_VERIFY") {
            if (clickNodeByKeywords(root, listOf("confirmer", "confirm"))) {
                lastAction = "Voatsindry Confirmer"
                return
            }
            if (clickNodeByKeywords(root, listOf("vérifier", "verifier", "verify", "check"))) {
                completedTasks += 1
                lastAction = "Vita $completedTasks/$maxTasks • Actualisation"
                phase = "D2_IG_ICON"
                handler.postDelayed({
                    if (isRunning) triggerRefresh(root)
                }, 1500L)
                return
            }
        }

        if (hasAnyText(root, listOf("twitter", "liker"))) {
            lastAction = "Twitter/Liker -> Actualisation"
            phase = "D2_IG_ICON"
            triggerRefresh(root)
            return
        }

        if (hasAnyText(root, listOf("place en prise", "en prise"))) {
            if (clickNodeByKeywords(root, listOf("tâche suivant", "tache suivant", "next task", "suivant"))) {
                lastAction = "Place en prise -> Suivant"
                phase = "D4_SELECT_TASK"
                return
            }
        }

        if (clickInstagramLinkNode(root)) {
            lastAction = "Manokatra lien IG"
            phase = "D7_FOLLOW"
            return
        }

        if (phase == "D5_COMMENCER" || hasAnyText(root, listOf("commencer", "start"))) {
            if (clickNodeByKeywords(root, listOf("commencer", "start"))) {
                lastAction = "D5: Commencer"
                phase = "D5_CHECK_RESULT"
                return
            }
        }

        if (phase == "D4_SELECT_TASK" || phase == "D2_IG_ICON") {
            if (clickAbonnementTaskNode(root)) {
                lastAction = "D4: Misafidy asa Abonnement"
                phase = "D5_COMMENCER"
                return
            }
        }

        if (clickInstagramIconNode(root)) {
            lastAction = "D2: Icone Instagram"
            phase = "D4_SELECT_TASK"
            return
        }

        lastAction = "Miandry pejy..."
    }

    private fun triggerRefresh(root: AccessibilityNodeInfo) {
        if (!clickNodeByKeywords(root, listOf("actualiser", "refresh", "reload"))) {
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
    }

    private fun hasAnyText(node: AccessibilityNodeInfo?, keywords: List<String>): Boolean {
        if (node == null) return false
        val txt = (node.text?.toString() ?: "") + " " + (node.contentDescription?.toString() ?: "")
        val lower = txt.lowercase()
        if (keywords.any { lower.contains(it) }) return true
        for (i in 0 until node.childCount) {
            if (hasAnyText(node.getChild(i), keywords)) return true
        }
        return false
    }

    private fun clickNodeByKeywords(node: AccessibilityNodeInfo?, keywords: List<String>): Boolean {
        if (node == null) return false
        val txt = ((node.text?.toString() ?: "") + " " + (node.contentDescription?.toString() ?: "")).trim().lowercase()
        if (txt.isNotEmpty() && txt.length < 90 && keywords.any { txt.contains(it) }) {
            if (performClickUp(node)) return true
        }
        for (i in 0 until node.childCount) {
            if (clickNodeByKeywords(node.getChild(i), keywords)) return true
        }
        return false
    }

    private fun clickAbonnementTaskNode(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        val txt = ((node.text?.toString() ?: "") + " " + (node.contentDescription?.toString() ?: "")).trim().lowercase()
        if (txt.contains("abonnement") && !txt.contains("twitter") && !txt.contains("liker")) {
            if (performClickUp(node)) return true
        }
        for (i in 0 until node.childCount) {
            if (clickAbonnementTaskNode(node.getChild(i))) return true
        }
        return false
    }

    private fun clickInstagramLinkNode(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        val txt = ((node.text?.toString() ?: "") + " " + (node.contentDescription?.toString() ?: "")).trim().lowercase()
        if (txt.contains("instagram.com") || txt.startsWith("@")) {
            if (performClickUp(node)) return true
        }
        for (i in 0 until node.childCount) {
            if (clickInstagramLinkNode(node.getChild(i))) return true
        }
        return false
    }

    private fun clickInstagramIconNode(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        val txt = ((node.text?.toString() ?: "") + " " + (node.contentDescription?.toString() ?: "")).trim().lowercase()
        if (txt == "instagram" || txt.contains("instagram")) {
            if (performClickUp(node)) return true
        }
        for (i in 0 until node.childCount) {
            if (clickInstagramIconNode(node.getChild(i))) return true
        }
        return false
    }

    private fun performClickUp(target: AccessibilityNodeInfo?): Boolean {
        var cur = target
        var depth = 0
        while (cur != null && depth < 5) {
            if (cur.isClickable && cur.isEnabled) {
                return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            cur = cur.parent
            depth += 1
        }
        return false
    }
}
