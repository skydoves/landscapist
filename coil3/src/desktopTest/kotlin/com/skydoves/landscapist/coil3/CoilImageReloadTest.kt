/*
 * Designed and developed by 2020-2023 skydoves (Jaewoong Eum)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.skydoves.landscapist.coil3

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.size.Scale
import com.skydoves.landscapist.ImageOptions
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The decode scale follows [ImageOptions.contentScale] when the request leaves it unset, so the
 * image has to be decoded again when a content scale change changes that scale.
 */
@OptIn(ExperimentalTestApi::class)
class CoilImageReloadTest {

  private val context = PlatformContext.INSTANCE

  /** The scale of every request the loader executes. */
  private val decodeScales = CopyOnWriteArrayList<Scale>()

  private val imageLoader = ImageLoader.Builder(context)
    .components {
      add(
        Interceptor { chain ->
          decodeScales += chain.request.scale
          ErrorResult(image = null, request = chain.request, throwable = IllegalStateException())
        },
      )
    }
    .build()

  @Test
  fun `switching from fit to crop decodes again to fill the bounds`() = runComposeUiTest {
    var imageOptions by mutableStateOf(ImageOptions(contentScale = ContentScale.Fit))
    setImage(request()) { imageOptions }
    awaitDecodes(1)

    imageOptions = ImageOptions(contentScale = ContentScale.Crop)
    awaitDecodes(2)

    assertEquals(listOf(Scale.FIT, Scale.FILL), decodeScales.toList())
  }

  @Test
  fun `changes that keep the decode scale do not decode again`() = runComposeUiTest {
    var imageOptions by mutableStateOf(ImageOptions(contentScale = ContentScale.Crop))
    setImage(request()) { imageOptions }
    awaitDecodes(1)

    imageOptions = ImageOptions(contentScale = ContentScale.FillBounds)
    settle()
    imageOptions = ImageOptions(contentScale = ContentScale.FillBounds, alpha = 0.5f)
    settle()

    assertEquals(listOf(Scale.FILL), decodeScales.toList())
  }

  @Test
  fun `a scale set on the request is not reloaded by content scale changes`() = runComposeUiTest {
    var imageOptions by mutableStateOf(ImageOptions(contentScale = ContentScale.Fit))
    setImage(request(scale = Scale.FIT)) { imageOptions }
    awaitDecodes(1)

    imageOptions = ImageOptions(contentScale = ContentScale.Crop)
    settle()

    assertEquals(listOf(Scale.FIT), decodeScales.toList())
  }

  private fun request(scale: Scale? = null): ImageRequest =
    ImageRequest.Builder(context)
      .data("https://example.com/image.png")
      .apply { if (scale != null) scale(scale) }
      .build()

  private fun ComposeUiTest.setImage(request: ImageRequest, imageOptions: () -> ImageOptions) {
    setContent {
      CoilImage(
        imageRequest = { request },
        modifier = Modifier.size(100.dp),
        imageLoader = { imageLoader },
        imageOptions = imageOptions(),
      )
    }
  }

  /** Loads run off the composition, so wait on the loader itself rather than on idle. */
  private fun ComposeUiTest.awaitDecodes(count: Int) {
    waitUntil(timeoutMillis = 5_000) { decodeScales.size >= count }
  }

  /** Gives a load that should not start the time it would have taken to show up. */
  private fun ComposeUiTest.settle() {
    waitForIdle()
    Thread.sleep(300)
    waitForIdle()
  }
}
