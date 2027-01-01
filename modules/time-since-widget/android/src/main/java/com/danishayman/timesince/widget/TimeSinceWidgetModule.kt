package com.danishayman.timesince.widget

import android.content.Context
import expo.modules.kotlin.exception.Exceptions
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

/** What JavaScript calls; see `src/widgets/native-widget-android.ts`. */
class TimeSinceWidgetModule : Module() {
  private val context: Context
    get() = appContext.reactContext?.applicationContext ?: throw Exceptions.ReactContextLost()

  override fun definition() = ModuleDefinition {
    Name("TimeSinceWidget")

    AsyncFunction("render") { widgetId: Int, snapshotJson: String ->
      WidgetUpdater.render(context, widgetId, snapshotJson)
    }

    AsyncFunction("forget") { widgetId: Int ->
      WidgetUpdater.forget(context, widgetId)
    }
  }
}
