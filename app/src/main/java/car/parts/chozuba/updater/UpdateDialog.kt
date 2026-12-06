
package car.parts.chozuba.updater

import car.parts.chozuba.R
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import car.parts.chozuba.ui.theme.AppScrollStateScrollbar

private val UpdateOrange = Color(0xFFFF7626)
private val UpdateBackground = Color(0xFF22252B)
private val UpdateSecondary = Color(0xFFAAAAAA)

@Composable
fun UpdateDialog(
    version: String,
    newVersion: String,
    versionCode: Int,
    newVersionCode: Int,
    currentSize: String,
    newSize: String,
    changelog: String,
    isDownloading: Boolean,
    downloadProgress: Float,
    downloadedSize: String,
    totalDownloadSize: String,
    isDownloaded: Boolean,
    onDownload: () -> Unit,
    errorMessage: String?,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onRedownload: () -> Unit,
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Card(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = UpdateBackground
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                if (isDownloading) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF1B1D22)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                progress = { downloadProgress.coerceIn(0f, 1f) },
                                color = UpdateOrange,
                                trackColor = Color.DarkGray,
                                strokeWidth = 5.dp,
                                modifier = Modifier.size(64.dp)
                            )

                            Spacer(Modifier.height(16.dp))

                            Text(
                                "${(downloadProgress * 100).toInt()}%",
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(6.dp))

                            Text(
                                "Downloading update...",
                                color = UpdateSecondary,
                                fontSize = 13.sp
                            )

                            Spacer(Modifier.height(14.dp))

                            LinearProgressIndicator(
                                progress = { downloadProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp),
                                color = UpdateOrange,
                                trackColor = Color.DarkGray
                            )

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    downloadedSize,
                                    color = UpdateSecondary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    totalDownloadSize,
                                    color = UpdateSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.size(96.dp),
                        shape = CircleShape,
                        color = UpdateOrange.copy(alpha = 0.14f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.vector_cloud_download_24),
                                contentDescription = "Download update",
                                modifier = Modifier.size(56.dp),
                                tint = UpdateOrange
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    // Header
                    Text(
                        text = "CAR PARTS  ·  UPDATER",
                        color = UpdateSecondary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                }

                Spacer(Modifier.height(16.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1B1D22)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding( start = 18.dp, end = 18.dp, top = 4.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "$version ➾ $newVersion",
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = UpdateOrange.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    "VERSION",
                                    modifier = Modifier.padding(
                                        horizontal = 12.dp,
                                        vertical = 7.dp
                                    ),
                                    color = UpdateOrange,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        HorizontalDivider(color = Color(0xFF34363B))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text( "$currentSize ➾ $newSize",
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = UpdateOrange.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    "SIZE",
                                    modifier = Modifier.padding(
                                        horizontal = 12.dp,
                                        vertical = 7.dp
                                    ),
                                    color = UpdateOrange,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0xFF34363B))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Version code",
                                color = UpdateSecondary,
                                fontSize = 13.sp
                            )
                            Text(
                                text =  "$versionCode ➾ $newVersionCode",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                HorizontalDivider(color = Color.DarkGray)

                Spacer(Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    val changelogScrollState = rememberScrollState()

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "What's new in $newVersion ",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.width(8.dp))

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = UpdateOrange.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "RELEASE NOTES",
                                modifier = Modifier.padding(
                                    horizontal = 7.dp,
                                    vertical = 4.dp
                                ),
                                color = UpdateOrange,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 250.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF1B1D22)
                        )
                    ) {
                        Box {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(changelogScrollState)
                                    .padding(16.dp)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = changelog,
                                    color = UpdateSecondary,
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp
                                )
                            }

                            AppScrollStateScrollbar(
                                scrollState = changelogScrollState,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .padding(vertical = 8.dp, horizontal = 3.dp),
                                thickness = 2f
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                if (errorMessage != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF351D20)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "!",
                                color = Color(0xFFFF6B6B),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.width(12.dp))

                            Text(
                                text = errorMessage,
                                color = Color(0xFFFFB4AB),
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                }

                if (isDownloading) {
                    OutlinedButton(
                        onClick = onCancelDownload,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel download", color = Color.White)
                    }

                } else if (isDownloaded) {
                    Button(
                        onClick = onInstall,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UpdateOrange
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Install now", fontWeight = FontWeight.Bold)
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onRedownload,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Redownload")
                    }

                } else {
                    Button(
                        onClick = onDownload,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UpdateOrange
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Download update", fontWeight = FontWeight.Bold)
                    }
                }


                Spacer(Modifier.height(8.dp))

                TextButton(
                    onClick = onClose,
                    enabled = !isDownloading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Close",
                        color = UpdateSecondary
                    )
                }
            }
        }
    }
}
