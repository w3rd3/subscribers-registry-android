@file:OptIn(ExperimentalMaterial3Api::class)

package com.freebuff.subscribers.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freebuff.subscribers.ui.theme.LocalAppColors

@Composable
fun SettingsScreen(
    dark: Boolean,
    onSetDark: (Boolean) -> Unit,
    vm: SubscribersViewModel,
    modifier: Modifier = Modifier
) {
    val c = LocalAppColors.current
    var dbUrl by rememberSaveable { mutableStateOf(vm.config.dbUrl) }
    var apiKey by rememberSaveable { mutableStateOf(vm.config.apiKey) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = c.card),
            border = androidx.compose.foundation.BorderStroke(1.dp, c.line)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("الوضع الداكن", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.ink)
                    Text(
                        "تبديل مظهر التطبيق بين الفاتح والمظلم",
                        fontSize = 11.sp,
                        color = c.muted
                    )
                }
                Switch(
                    checked = dark,
                    onCheckedChange = onSetDark,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = c.primary,
                        checkedThumbColor = Color.White,
                        uncheckedTrackColor = c.line,
                        uncheckedThumbColor = c.muted
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = c.card),
            border = androidx.compose.foundation.BorderStroke(1.dp, c.line)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "ربط Firebase — Realtime Database",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.ink
                )
                Text(
                    "تُحفظ البيانات محلياً دائماً، ويُضاف التزامن السحابي عند إدخال بيانات القاعدة.",
                    fontSize = 11.sp,
                    color = c.muted
                )
                Spacer(Modifier.height(12.dp))

                Text("رابط قاعدة البيانات", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = c.formLabel)
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = dbUrl,
                    onValueChange = {
                        dbUrl = it
                        vm.saveConfig(it, apiKey)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("https://my-app-default-rtdb.firebaseio.com", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = settingsFieldColors()
                )

                Spacer(Modifier.height(10.dp))
                Text("مفتاح API (Web API Key)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = c.formLabel)
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = {
                        apiKey = it
                        vm.saveConfig(dbUrl, it)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("AIza...", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = settingsFieldColors()
                )

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            vm.saveConfig(dbUrl, apiKey)
                            vm.connect()
                        },
                        enabled = !vm.busy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                    ) {
                        Text(if (vm.busy) "جارٍ العمل..." else "اتصال ومزامنة", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            vm.saveConfig(dbUrl, apiKey)
                            vm.pushOnly()
                        },
                        enabled = !vm.busy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("رفع البيانات", fontWeight = FontWeight.Bold, color = c.primary, fontSize = 12.5.sp)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = c.muted, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(vm.status, fontSize = 11.5.sp, color = c.ink, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.disconnect() }) {
                        Text("قطع الاتصال", fontSize = 11.sp, color = c.red)
                    }
                }

                if (vm.lastSync.isNotBlank()) {
                    Text("آخر مزامنة: ${vm.lastSync}", fontSize = 10.5.sp, color = c.muted)
                }

                if (vm.error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        vm.error ?: "",
                        fontSize = 11.5.sp,
                        color = c.red,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.redSoft, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    )
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = c.line)
                Spacer(Modifier.height(10.dp))
                Row {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = c.muted, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text("قواعد القراءة والكتابة", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.ink)
                        Text(
                            "فعّل Anonymous في Authentication، وضع القاعدة:\n" +
                                "{\"rules\":{\"subscribers\":{\".read\":\"auth != null\",\".write\":\"auth != null\"}}}",
                            fontSize = 10.sp,
                            color = c.muted,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun settingsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = LocalAppColors.current.fieldBg,
    unfocusedContainerColor = LocalAppColors.current.fieldBg,
    focusedTextColor = LocalAppColors.current.ink,
    unfocusedTextColor = LocalAppColors.current.ink,
    focusedBorderColor = LocalAppColors.current.primary,
    unfocusedBorderColor = LocalAppColors.current.line
)
