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
@file:Suppress("unused")

package com.skydoves.landscapist.coil3

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.ImageResult
import coil3.size.Scale
import coil3.size.SizeResolver
import com.skydoves.landscapist.DataSource
import com.skydoves.landscapist.ImageLoad
import com.skydoves.landscapist.ImageLoadState
import com.skydoves.landscapist.ImageOptions
import com.skydoves.landscapist.LandscapistImage
import com.skydoves.landscapist.StableHolder
import com.skydoves.landscapist.components.ComposeFailureStatePlugins
import com.skydoves.landscapist.components.ComposeLoadingStatePlugins
import com.skydoves.landscapist.components.ComposeSuccessStatePlugins
import com.skydoves.landscapist.components.ComposeWithComposablePlugins
import com.skydoves.landscapist.components.ImageComponent
import com.skydoves.landscapist.components.imagePlugins
import com.skydoves.landscapist.components.rememberImageComponent
import com.skydoves.landscapist.constraints.Constrainable
import com.skydoves.landscapist.constraints.constraint
import com.skydoves.landscapist.crossfade.CrossfadePlugin
import com.skydoves.landscapist.crossfade.CrossfadeWithEffect
import com.skydoves.landscapist.plugins.ImagePlugin
import kotlinx.coroutines.flow.channelFlow

/**
 * Load and render an image with the given [imageModel] from the network or local storage.
 *
 * Supported types for the [imageModel] are the below:
 *
 * ```
 * CoilImage(
 * imageModel = { imageModel },
 * modifier = modifier,
 * imageOptions = ImageOptions(contentScale = ContentScale.Crop),
 * loading = {
 *   Box(modifier = Modifier.matchParentSize()) {
 *     CircularProgressIndicator(
 *        modifier = Modifier.align(Alignment.Center)
 *     )
 *   }
 * },
 * failure = {
 *   Text(text = "image request failed.")
 * })
 * ```
 *
 * @param imageModel The data model to request image. See [ImageRequest.Builder.data] for types allowed.
 * @param modifier [Modifier] used to adjust the layout or drawing content.
 * @param imageLoader The [ImageLoader] to use when requesting the image.
 * @param component An image component that conjuncts pluggable [ImagePlugin]s.
 * @param requestListener A class for monitoring the status of a request while images load.
 * @param imageOptions Represents parameters to load generic [Image] Composable.
 * @param onImageStateChanged An image state change listener will be triggered whenever the image state is changed.
 * @param previewPlaceholder A painter that is specifically rendered when this function operates in preview mode.
 * @param loading Content to be displayed when the request is in progress.
 * @param success Content to be displayed when the request is succeeded.
 * @param failure Content to be displayed when the request is failed.
 */
@Composable
public fun CoilImage(
  imageModel: () -> Any?,
  modifier: Modifier = Modifier,
  imageLoader: @Composable () -> ImageLoader = { LocalCoilProvider.getCoilImageLoader() },
  component: ImageComponent = rememberImageComponent {},
  requestListener: (() -> ImageRequest.Listener)? = null,
  imageOptions: ImageOptions = ImageOptions.Default,
  onImageStateChanged: (CoilImageState) -> Unit = {},
  previewPlaceholder: Painter? = null,
  loading: @Composable (BoxScope.(imageState: CoilImageState.Loading) -> Unit)? = null,
  success: @Composable (
    BoxScope.(
      imageState: CoilImageState.Success,
      painter: Painter,
    ) -> Unit
  )? = null,
  failure: @Composable (BoxScope.(imageState: CoilImageState.Failure) -> Unit)? = null,
) {
  val imageRequest =
    buildImageRequest(data = imageModel.invoke(), requestListener = requestListener?.invoke())
  CoilImage(
    imageRequest = { imageRequest },
    imageLoader = imageLoader,
    component = component,
    modifier = modifier,
    imageOptions = imageOptions,
    onImageStateChanged = onImageStateChanged,
    previewPlaceholder = previewPlaceholder,
    loading = loading,
    success = success,
    failure = failure,
  )
}

/**
 * Load and render an image with the given [imageRequest] from the network or local storage.
 *
 * ```
 * CoilImage(
 * imageRequest = {
 *   ImageRequest.Builder(context)
 *      .data(imageModel)
 *      .lifecycle(lifecycleOwner)
 *      .build()
 * },
 * modifier = modifier,
 * loading = {
 *   Box(modifier = Modifier.matchParentSize()) {
 *     CircularProgressIndicator(
 *        modifier = Modifier.align(Alignment.Center)
 *     )
 *   }
 * },
 * failure = {
 *   Text(text = "image request failed.")
 * })
 * ```
 *
 * @param imageRequest The request to execute.
 * @param modifier [Modifier] used to adjust the layout or drawing content.
 * @param imageLoader The [ImageLoader] to use when requesting the image.
 * @param component An image component that conjuncts pluggable [ImagePlugin]s.
 * @param imageOptions Represents parameters to load generic [Image] Composable.
 * @param onImageStateChanged An image state change listener will be triggered whenever the image state is changed.
 * @param previewPlaceholder A painter that is specifically rendered when this function operates in preview mode.
 * @param loading Content to be displayed when the request is in progress.
 * @param success Content to be displayed when the request is succeeded.
 * @param failure Content to be displayed when the request is failed.
 */
@Composable
public fun CoilImage(
  imageRequest: () -> ImageRequest,
  modifier: Modifier = Modifier,
  imageLoader: @Composable () -> ImageLoader = { LocalCoilProvider.getCoilImageLoader() },
  component: ImageComponent = rememberImageComponent {},
  imageOptions: ImageOptions = ImageOptions.Default,
  onImageStateChanged: (CoilImageState) -> Unit = {},
  previewPlaceholder: Painter? = null,
  loading: @Composable (BoxScope.(imageState: CoilImageState.Loading) -> Unit)? = null,
  success: @Composable (
    BoxScope.(
      imageState: CoilImageState.Success,
      painter: Painter,
    ) -> Unit
  )? = null,
  failure: @Composable (BoxScope.(imageState: CoilImageState.Failure) -> Unit)? = null,
) {
  if (LocalInspectionMode.current && previewPlaceholder != null) {
    with(imageOptions) {
      Image(
        modifier = modifier,
        painter = previewPlaceholder,
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        colorFilter = colorFilter,
        contentDescription = contentDescription,
      )
      return
    }
  }

  CoilImage(
    recomposeKey = StableHolder(imageRequest.invoke()),
    imageLoader = StableHolder(imageLoader.invoke()),
    imageOptions = imageOptions,
    modifier = modifier,
  ) ImageRequest@{ imageState ->

    val coilImageState: CoilImageState = remember(imageState) {
      imageState.toCoilImageState().apply {
        onImageStateChanged.invoke(this)
      }
    }

    // Scanned on every composition rather than remembered on the component. An ImagePluginComponent
    // is mutable and has no equality, so a remembered lookup would keep a plugin a caller has since
    // removed, and the crossfade would keep animating with a duration nobody asked for. The scan
    // allocates nothing, which is what made remembering it look worthwhile.
    val plugins = component.imagePlugins
    var crossfadePlugin: CrossfadePlugin? = null
    for (index in plugins.indices) {
      val plugin = plugins[index]
      if (plugin is CrossfadePlugin) {
        crossfadePlugin = plugin
        break
      }
    }

    CrossfadeWithEffect(
      targetState = coilImageState,
      durationMs = crossfadePlugin?.duration ?: 0,
      contentKey = { coilImageState },
      enabled = crossfadePlugin != null,
    ) {
      when (coilImageState) {
        is CoilImageState.None,
        is CoilImageState.Loading,
        -> {
          component.ComposeLoadingStatePlugins(
            modifier = Modifier.constraint(this),
            imageOptions = imageOptions,
            executor = { size ->
              CoilThumbnail(
                requestSize = size,
                recomposeKey = StableHolder(imageRequest.invoke()),
                imageLoader = StableHolder(imageLoader.invoke()),
                imageOptions = imageOptions,
              )
            },
          )
          loading?.invoke(this, CoilImageState.Loading)
        }

        is CoilImageState.Failure -> {
          component.ComposeFailureStatePlugins(
            modifier = Modifier.constraint(this),
            imageOptions = imageOptions,
            reason = coilImageState.reason,
          )
          failure?.invoke(this, coilImageState)
        }

        is CoilImageState.Success -> {
          val boxScope = this
          val loader = imageLoader.invoke()
          val model = imageRequest.invoke().data

          component.ComposeSuccessStatePlugins(
            modifier = Modifier.constraint(this),
            imageModel = model,
            imageOptions = imageOptions,
            imageBitmap = coilImageState.imageBitmap,
          )

          val image = coilImageState.image ?: return@CrossfadeWithEffect
          val painter = rememberImagePainter(image = image, imagePlugins = component.imagePlugins)

          // Wrap with source file provider for sub-sampling support (Android only)
          ProvideCoilSourceFile(
            imageLoader = loader,
            imageModel = model,
            dataSource = coilImageState.dataSource,
          ) {
            component.ComposeWithComposablePlugins {
              if (success != null) {
                success.invoke(boxScope, coilImageState, painter)
              } else {
                imageOptions.LandscapistImage(
                  modifier = Modifier
                    .constraint(boxScope)
                    .testTag(imageOptions.tag),
                  painter = painter,
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Requests loading an image and create a composable that provides the current state [ImageLoadState] of the content.
 *
 * ```
 * CoilImage(
 * recomposeKey = ImageRequest.Builder(context)
 *      .data(imageModel)
 *      .lifecycle(lifecycleOwner)
 *      .build(),
 * modifier = modifier,
 * ) { imageState ->
 *   when (val coilImageState = imageState.toCoilImageState()) {
 *     is CoilImageState.None -> // do something
 *     is CoilImageState.Loading -> // do something
 *     is CoilImageState.Failure -> // do something
 *     is CoilImageState.Success ->  // do something
 *   }
 * }
 * ```
 *
 * @param recomposeKey The request to execute.
 * @param modifier [Modifier] used to adjust the layout or drawing content.
 * @param imageOptions Represents parameters to load generic [Image] Composable.
 * @param imageLoader The [ImageLoader] to use when requesting the image.
 * @param content Content to be displayed for the given state.
 */
@Composable
private fun CoilImage(
  recomposeKey: StableHolder<ImageRequest>,
  modifier: Modifier = Modifier,
  imageOptions: ImageOptions,
  imageLoader: StableHolder<ImageLoader> = StableHolder(LocalCoilProvider.getCoilImageLoader()),
  content: @Composable BoxWithConstraintsScope.(imageState: ImageLoadState) -> Unit,
) {
  val context = platformContext
  val request = rememberRequestWithConstraints(
    request = recomposeKey.value,
    imageOptions = imageOptions,
  )
  val constrainable: Constrainable? =
    remember(recomposeKey, imageOptions) { (request.sizeResolver) as? Constrainable }

  ImageLoad(
    recomposeKey = recomposeKey.value.loadKey(imageOptions),
    constrainable = constrainable,
    executeImageRequest = {
      channelFlow {
        val newBuilder = request.newBuilder(context).target(
          onStart = { trySend(ImageLoadState.Loading) },
        ).build()

        val result = imageLoader.value.execute(newBuilder).toResult()
        send(result)
      }
    },
    imageOptions = imageOptions,
    modifier = modifier,
    content = content,
  )
}

@Composable
private fun CoilThumbnail(
  requestSize: IntSize,
  recomposeKey: StableHolder<ImageRequest>,
  imageOptions: ImageOptions,
  imageLoader: StableHolder<ImageLoader> = StableHolder(LocalCoilProvider.getCoilImageLoader()),
) {
  CoilImage(
    recomposeKey = recomposeKey,
    imageLoader = imageLoader,
    imageOptions = imageOptions.copy(requestSize = requestSize),
  ) ImageRequest@{ imageState ->
    val coilImageState = imageState.toCoilImageState()
    if (coilImageState is CoilImageState.Success) {
      val image = coilImageState.image ?: return@ImageRequest
      val painter = rememberImagePainter(image = image, imagePlugins = emptyList())
      imageOptions.LandscapistImage(
        modifier = Modifier,
        painter = painter,
      )
    }
  }
}

private fun ImageResult.toResult(): ImageLoadState = when (this) {
  is coil3.request.SuccessResult -> {
    ImageLoadState.Success(
      data = image,
      dataSource = dataSource.toDataSource(),
    )
  }

  is coil3.request.ErrorResult -> {
    ImageLoadState.Failure(
      data = image,
      reason = throwable,
    )
  }
}

private fun coil3.decode.DataSource.toDataSource(): DataSource = when (this) {
  coil3.decode.DataSource.NETWORK -> DataSource.NETWORK
  coil3.decode.DataSource.MEMORY -> DataSource.MEMORY
  coil3.decode.DataSource.MEMORY_CACHE -> DataSource.MEMORY
  coil3.decode.DataSource.DISK -> DataSource.DISK
}

@Composable
internal fun rememberRequestWithConstraints(
  request: ImageRequest,
  imageOptions: ImageOptions,
): ImageRequest {
  return remember(request, imageOptions) { request.withConstraints(imageOptions) }
}

/**
 * Fills in what the request leaves undefined from [imageOptions]: the size resolver and the
 * [Scale] Coil decodes with.
 *
 * Without a scale, Coil decodes with [Scale.FIT]: an image shown with [ContentScale.Crop] would be
 * decoded to fit inside the bounds and then upscaled to fill them, which is blurry whenever its
 * aspect ratio differs from the bounds. Coil's own `AsyncImage` derives the scale the same way.
 */
internal fun ImageRequest.withConstraints(imageOptions: ImageOptions): ImageRequest {
  val needsSize = defined.sizeResolver == null
  val needsScale = defined.scale == null
  if (!needsSize && !needsScale) return this
  return newBuilder().apply {
    if (needsSize) size(imageOptions.toSizeResolver())
    if (needsScale) scale(imageOptions.contentScale.toCoilScale())
  }.build()
}

private fun ImageOptions.toSizeResolver(): SizeResolver = when {
  isValidSize -> SizeResolver(
    coil3.size.Size(
      width = requestSize.width,
      height = requestSize.height,
    ),
  )
  contentScale == ContentScale.None -> SizeResolver(coil3.size.Size.ORIGINAL)
  else -> ConstraintsSizeResolver()
}

/**
 * The [Scale] Coil should decode with for a [ContentScale], mirroring Coil's `AsyncImage`:
 * [ContentScale.Fit] and [ContentScale.Inside] decode to fit inside the bounds, the rest to fill them.
 */
internal fun ContentScale.toCoilScale(): Scale = when (this) {
  ContentScale.Fit, ContentScale.Inside -> Scale.FIT
  else -> Scale.FILL
}

/**
 * The key a load runs under: the request, plus the decode scale [withConstraints] derives from
 * [ImageOptions.contentScale] when the request leaves it unset.
 *
 * `ImageLoad` restarts only when its key or the loading options change, and treats `contentScale`
 * as rendering-only. Once the decode scale follows `contentScale`, switching between
 * [ContentScale.Fit] and [ContentScale.Crop] has to decode again, or the crop keeps upscaling a
 * fit-decoded bitmap. Changes that keep the decode scale, and a scale set on the request, keep the
 * running load.
 */
private data class CoilLoadKey(val request: ImageRequest, val derivedScale: Scale?)

private fun ImageRequest.loadKey(imageOptions: ImageOptions): CoilLoadKey = CoilLoadKey(
  request = this,
  derivedScale = if (defined.scale == null) imageOptions.contentScale.toCoilScale() else null,
)
