package com.dayflow.timetable.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.dayflow.timetable.data.model.EnergyImpact
import com.dayflow.timetable.data.model.TaskCategory

fun TaskCategory.aspectIcon(): ImageVector = when (this) {
    TaskCategory.HEALTH -> Icons.Default.Favorite
    TaskCategory.KNOWLEDGE -> Icons.AutoMirrored.Filled.MenuBook
    TaskCategory.CAREER -> Icons.Default.Work
    TaskCategory.WEALTH -> Icons.Default.AccountBalanceWallet
    TaskCategory.RELATIONSHIP -> Icons.Default.Groups
    TaskCategory.SPIRITUALITY -> Icons.Default.SelfImprovement
    TaskCategory.LIFESTYLE -> Icons.Default.Spa
}

fun EnergyImpact.impactIcon(): ImageVector = when (this) {
    EnergyImpact.ENERGIZING -> Icons.Default.Bolt
    EnergyImpact.NEUTRAL -> Icons.Default.HorizontalRule
    EnergyImpact.DRAINING -> Icons.Default.BatteryAlert
}
