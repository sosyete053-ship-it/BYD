package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BydTrim
import com.example.data.model.DriveMode
import com.example.data.model.VehicleTelemetry
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CockpitNavy
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureIce
import com.example.ui.theme.TelemetryCyan

@Composable
fun VehicleTelemetryScreen(
    telemetry: VehicleTelemetry,
    drivingLockManual: Boolean,
    onSelectTrim: (BydTrim) -> Unit,
    onSelectDriveMode: (DriveMode) -> Unit,
    onBatteryChange: (Int) -> Unit,
    onFuelChange: (Int) -> Unit,
    onSpeedChange: (Int) -> Unit,
    onManualLockChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Studio Render Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(CockpitNavy)
        ) {
            Image(
                painter = painterResource(R.drawable.img_byd_seal_u),
                contentDescription = "BYD Seal U DM-i",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.85f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text("BYD Seal U DM-i", style = MaterialTheme.typography.headlineMedium, color = PureIce)
                    Text("${telemetry.trim.title} • ${telemetry.trim.batteryKwh} kWh Blade • ${telemetry.trim.tankLiters} L Depo", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                }
                Surface(color = AmberSoft, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, AmberCaution)) {
                    Text(
                        "SİMÜLASYON",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberCaution,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Holographic Live Filling Battery & Range Ring
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            com.example.ui.components.HoloBatteryRing(
                batteryPercent = telemetry.batteryPercent,
                rangeKm = telemetry.totalRangeKm,
                authorized = true,
                size = 180.dp
            )
        }

        // KPI Summary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EnergyKpiCard("Batarya", "%${telemetry.batteryPercent}", "${telemetry.evRangeKm} km EV", TelemetryCyan, Modifier.weight(1f))
            EnergyKpiCard("Yakıt", "%${telemetry.fuelPercent}", "${telemetry.fuelLitersRemaining} L kalan", AmberCaution, Modifier.weight(1f))
            EnergyKpiCard("Toplam Menzil", "${telemetry.totalRangeKm} km", telemetry.driveMode.label, ElectricBlue, Modifier.weight(1f))
        }

        // Official BYD API Honesty Banner
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, HairlineSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = AmberCaution)
                Text(
                    "Resmi BYD Bulut/CAN API bağlantısı bağlı değil. Araç verileri ayarlanabilir simülasyon profilinden beslenir ve gerçek cihaz GPS/Bluetooth verilerinden ayrı tutulur.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoolSlate
                )
            }
        }

        // Trim Profile Selector
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, HairlineSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Donanım Profili", style = MaterialTheme.typography.titleMedium, color = PureIce)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BydTrim.entries.forEach { trim ->
                        FilterChip(
                            selected = telemetry.trim == trim,
                            onClick = { onSelectTrim(trim) },
                            label = { Text(trim.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlueSoft,
                                selectedLabelColor = ElectricBlue
                            ),
                            modifier = Modifier.testTag("trim_${trim.name.lowercase()}")
                        )
                    }
                }
                Text("Sürüş Modu", style = MaterialTheme.typography.titleMedium, color = PureIce)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DriveMode.entries.forEach { mode ->
                        FilterChip(
                            selected = telemetry.driveMode == mode,
                            onClick = { onSelectDriveMode(mode) },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlueSoft,
                                selectedLabelColor = TelemetryCyan
                            )
                        )
                    }
                }
            }
        }

        // Interactive Simulation Sliders
        Surface(
            color = CockpitNavy,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, HairlineSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Canlı Simülasyon Kontrolleri", style = MaterialTheme.typography.titleMedium, color = PureIce)

                SliderBlock(
                    label = "Blade Batarya Yüzdesi",
                    valueText = "%${telemetry.batteryPercent}",
                    value = telemetry.batteryPercent.toFloat(),
                    range = 0f..100f,
                    tint = TelemetryCyan,
                    onValueChange = { onBatteryChange(it.toInt()) }
                )
                SliderBlock(
                    label = "Yakıt Deposu (60 L)",
                    valueText = "%${telemetry.fuelPercent}",
                    value = telemetry.fuelPercent.toFloat(),
                    range = 0f..100f,
                    tint = AmberCaution,
                    onValueChange = { onFuelChange(it.toInt()) }
                )
                SliderBlock(
                    label = "Simüle Hız (Video Kilidi Testi)",
                    valueText = "${telemetry.simulatedSpeedKmh} km/sa",
                    value = telemetry.simulatedSpeedKmh.toFloat(),
                    range = 0f..160f,
                    tint = ElectricBlue,
                    onValueChange = { onSpeedChange(it.toInt()) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Manuel Sürüş Güvenlik Kilidi", style = MaterialTheme.typography.titleSmall, color = PureIce)
                        Text("Açıkken Canlı TV ve YouTube video görüntüsü gizlenir.", style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
                    }
                    Switch(checked = drivingLockManual, onCheckedChange = onManualLockChange)
                }
            }
        }
    }
}

@Composable
private fun EnergyKpiCard(
    title: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = ElevatedNavy,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineSlate)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = CoolSlate)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = PureIce)
        }
    }
}

@Composable
private fun SliderBlock(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    tint: Color,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = PureIce)
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = tint)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = tint,
                activeTrackColor = tint,
                inactiveTrackColor = HairlineSlate
            )
        )
    }
}
