package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.RedActivaAtmosphericBackground
import com.example.ui.components.ShieldSectionCard
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CivicSky
import com.example.ui.theme.PanicCrimson
import com.example.ui.theme.SafeEmerald
import com.example.utils.EmergencyActions

@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("privacy_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Políticas de Privacidad",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Red Activa · La Reja Cam · Argentina",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        RedActivaAtmosphericBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ShieldSectionCard(accentBorder = CivicSky.copy(alpha = 0.55f)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = SafeEmerald,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Compromiso con tu privacidad",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = "Red Activa es una red vecinal y familiar desarrollada junto a La Reja Cam. Recopilamos únicamente los datos mínimos necesarios para emitir alertas de pánico reales, mostrarte el mapa semáforo de tu zona y cuidar a tus familiares vinculados.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Última actualización: diciembre 2026 · Responsable: La Reja Cam (larejacam@gmail.com)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                item {
                    PrivacyPolicySectionCard(
                        icon = Icons.Filled.Lock,
                        accent = CivicSky,
                        title = "1. Cuenta y perfil vecinal",
                        body = "Al iniciar sesión con Google guardamos tu nombre, correo electrónico, teléfono de contacto, municipio y barrio para identificarte frente a vecinos y familiares, evitar falsas alarmas anónimas y permitir editar tus datos cuando quieras."
                    )
                }

                item {
                    PrivacyPolicySectionCard(
                        icon = Icons.Filled.LocationOn,
                        accent = SafeEmerald,
                        title = "2. Ubicación (GPS en vivo y segundo plano)",
                        body = "• Mapa Semáforo y Alertas: usamos tu ubicación declarada o GPS actual para detectar tu barrio y radio de 5 cuadras (550m).\n" +
                            "• Pánico real: tu domicilio o coordenadas exactas se muestran a los vecinos de la zona únicamente mientras la alerta está activa.\n" +
                            "• Familia y Zonas Habituales: tu GPS en vivo se envía solo a los familiares que vos aceptaste y únicamente cuando activás compartir ubicación, Regreso Seguro o una zona automática (Casa, Trabajo, Colegio). Al apagarlo, las coordenadas vuelven a enmascararse."
                    )
                }

                item {
                    PrivacyPolicySectionCard(
                        icon = Icons.Filled.MedicalServices,
                        accent = PanicCrimson,
                        title = "3. Ficha médica de emergencia",
                        body = "Cargar condiciones médicas, alergias o medicación habitual es totalmente opcional. Si completás esta ficha, se comparte exclusivamente dentro de una alerta de pánico activa para que vecinos y personal de emergencias (107/SAME) puedan asistirte mejor."
                    )
                }

                item {
                    PrivacyPolicySectionCard(
                        icon = Icons.Filled.FamilyRestroom,
                        accent = SafeEmerald,
                        title = "4. Agenda familiar, batería y avisos",
                        body = "Tus vínculos familiares requieren aceptación mutua mediante Código Familiar. Los familiares aceptados pueden ver tu estado ('Estoy bien', entrada/salida de zonas habituales), nivel aproximado de batería del dispositivo, mensajes del chat rápido y realizar llamadas o abrir WhatsApp con tu número registrado."
                    )
                }

                item {
                    PrivacyPolicySectionCard(
                        icon = Icons.Filled.PhotoLibrary,
                        accent = CautionAmber,
                        title = "5. Fotos y cámara sin acceso amplio a tu galería",
                        body = "Cuando adjuntás una foto a un reporte vecinal o elegís un avatar para un familiar, usamos el Selector oficial de Android (Photo Picker) o la cámara en ese instante. Nunca leemos el resto de tus fotos ni archivos."
                    )
                }

                item {
                    PrivacyPolicySectionCard(
                        icon = Icons.Filled.NotificationsActive,
                        accent = PanicCrimson,
                        title = "6. Guardia 24/7 y sonido de alerta",
                        body = "Si dejás activada la Guardia Vecinal 24/7, un servicio liviano en primer plano escucha alertas de tu barrio activo para sonar aunque el celular esté bloqueado. Podés desactivarla en cualquier momento desde Mi Red."
                    )
                }

                item {
                    PrivacyPolicySectionCard(
                        icon = Icons.Filled.DeleteSweep,
                        accent = CivicSky,
                        title = "7. Caducidad automática, publicidad y cero venta de datos",
                        body = "Los reportes vecinales y alertas en el mapa caducan automáticamente a las 24 horas para reflejar solo la situación actual del barrio. Nunca vendemos, alquilamos ni cedemos tus datos personales, ubicación GPS ni ficha médica a terceros.\n\n" +
                            "• Publicidad transparente (Start.io): para sostener el Plan Vecino gratuito, la app integra el SDK de Start.io y utiliza el ID de publicidad de Android (AD_ID) únicamente para mostrar un banner compacto inferior en pantallas tranquilas de lectura (Novedades, Municipio y Mi Red). Nunca se muestran anuncios en alertas activas, sobre el botón de pánico ni en Familia. Podés restablecer o limitar el AD_ID en cualquier momento desde Ajustes de Android > Privacidad / Google > Anuncios. Las cuentas con Plan Familia Plus o Prueba de 7 días activa no ven publicidad."
                    )
                }

                item {
                    PrivacyPolicySectionCard(
                        icon = Icons.Filled.Gavel,
                        accent = CautionAmber,
                        title = "8. Tus derechos (Ley 25.326 Argentina)",
                        body = "Tenés derecho a acceder, rectificar o eliminar tus datos en cualquier momento editando tu perfil, quitando familiares o solicitando la baja completa de tu cuenta y registros por correo."
                    )
                }

                item {
                    ShieldSectionCard(accentBorder = SafeEmerald.copy(alpha = 0.55f)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.BatteryStd, contentDescription = null, tint = SafeEmerald, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "¿Consultas o pedido de baja de datos?",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Button(
                                onClick = { EmergencyActions.openPrivacyEmail(context) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("privacy_contact_email_button")
                            ) {
                                Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Escribir a larejacam@gmail.com")
                            }
                            OutlinedButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Volver a la aplicación")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyPolicySectionCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    body: String
) {
    ShieldSectionCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
