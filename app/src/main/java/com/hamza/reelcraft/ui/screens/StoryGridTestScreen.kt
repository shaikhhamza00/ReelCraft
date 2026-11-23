package com.hamza.reelcraft.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hamza.reelcraft.data.AiGenerator
import com.hamza.reelcraft.model.SceneGenerator
import com.hamza.reelcraft.model.SlideData
import com.hamza.reelcraft.render.SceneRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.system.measureTimeMillis

data class StoryGridItem(
    val title: String,
    val slides: List<SlideData>,
    val bitmaps: List<Bitmap>,
    val renderTimeMs: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryGridTestScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val stories = listOf(
        "Shaam ka cricket match gali mein",
        "Gaon mein shaadi",
        "Imtihan mein fail hone wala student",
        "Bazaar mein khoya hua bachcha",
        "Space mein ek astronaut ki akeli raat",
        "Bus mein chadhi hui bakri"
    )

    val gridItems = remember { mutableStateListOf<StoryGridItem>() }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val list = mutableListOf<StoryGridItem>()
            for (storyTitle in stories) {
                val t0 = System.currentTimeMillis()
                val genRes = AiGenerator.generateSlidesForTopic(context, "Story", storyTitle, "")
                val slides = genRes.slides
                val bmps = mutableListOf<Bitmap>()
                slides.take(4).forEachIndexed { idx, slide ->
                    val bmp = Bitmap.createBitmap(180, 320, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    val spec = SceneGenerator.getContextualSpec(slide.body, slide.headline, slide.bgScene, slide.seed, idx, slides.size)
                    SceneRenderer.render(canvas, spec, 1.5f, idx, slides.size)
                    bmps.add(bmp)
                }
                val timeMs = System.currentTimeMillis() - t0
                list.add(StoryGridItem(storyTitle, slides, bmps, timeMs))
            }
            withContext(Dispatchers.Main) {
                gridItems.clear()
                gridItems.addAll(list)
                isLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Story Grid Test (6 Generic Stories)") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Back", color = Color.White) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0F172A), titleContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFF0B0B12))
        ) {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color.Cyan)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Generating 6 Storyboard Stories...", color = Color.LightGray)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(gridItems) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "🎬 ${item.title}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Cyan
                                )
                                Text(
                                    text = "Total Generation & Render Time: ${item.renderTimeMs}ms",
                                    fontSize = 11.sp,
                                    color = Color.LightGray
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item.bitmaps.forEachIndexed { sIdx, bmp ->
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Card(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(200.dp)
                                            ) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = "Slide $sIdx",
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Slide ${sIdx + 1}",
                                                fontSize = 10.sp,
                                                color = Color.LightGray
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
