package com.ironlog.fitnesstracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ironlog.fitnesstracker.data.local.entity.TargetMuscle
import com.ironlog.fitnesstracker.ui.theme.CyanContainer
import com.ironlog.fitnesstracker.ui.theme.CyanPrimary
import com.ironlog.fitnesstracker.ui.theme.SurfaceBorder
import com.ironlog.fitnesstracker.ui.theme.SurfaceElevated
import com.ironlog.fitnesstracker.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MuscleTagRow(
    primaryMuscles: List<TargetMuscle>,
    secondaryMuscles: List<TargetMuscle>,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (primaryMuscles.isEmpty() && secondaryMuscles.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        primaryMuscles.forEach { muscle ->
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = CyanContainer,
                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.5f))
            ) {
                Text(
                    text = if (compact) muscle.shortName else muscle.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
        secondaryMuscles.forEach { muscle ->
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Text(
                    text = "+ ${if (compact) muscle.shortName else muscle.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
    }
}
