package com.betterhv.eink.hanvon

import com.betterhv.eink.api.StylusSideButton

/** Exact port of hvNote's MemoView.checkPenbtnMode button-identification branch. */
internal object HanvonStylusFunctionKey {
  const val HANVON_FUNCTION_TOOL_TYPE = 6
  private const val TOOL_TYPE_FINGER = 1
  private const val SOURCE_STYLUS = 0x00004002
  private const val SIDE_KEY_1_STATE = 0x20
  private const val SIDE_KEY_2_STATE = 0x40
  private const val SIDE_KEY_3_STATE = 0x80

  fun classify(toolType: Int, buttonState: Int, source: Int = 0): StylusSideButton = when {
    // hvNote does not require TOOL_TYPE_STYLUS here. Some Hanvon ROMs encode
    // the primary side key solely as the vendor tool type 6.
    toolType == HANVON_FUNCTION_TOOL_TYPE || buttonState == SIDE_KEY_1_STATE ->
      StylusSideButton.SIDE_1

    buttonState == SIDE_KEY_2_STATE -> StylusSideButton.SIDE_2

    buttonState == SIDE_KEY_3_STATE -> StylusSideButton.SIDE_3

    // Observed on the target Hanvon device: Side1 rewrites the tip contact
    // to toolType=FINGER without setting a button bit, while the event source
    // remains 0x5002 (TOUCHSCREEN | STYLUS). Requiring the stylus source keeps
    // ordinary finger input (normally source 0x1002) out of this fallback.
    toolType == TOOL_TYPE_FINGER && buttonState == 0 &&
      source and SOURCE_STYLUS == SOURCE_STYLUS -> StylusSideButton.SIDE_1

    else -> StylusSideButton.NONE
  }

  fun isPressed(toolType: Int, buttonState: Int, source: Int = 0): Boolean =
    classify(toolType, buttonState, source) == StylusSideButton.SIDE_1

  /** UI click classification: explicit Side2/Side3 bits outrank the vendor Side1 tool fallback. */
  fun classifyClickModifier(toolType: Int, buttonState: Int, source: Int = 0): StylusSideButton = when {
    buttonState and SIDE_KEY_3_STATE != 0 -> StylusSideButton.SIDE_3
    buttonState and SIDE_KEY_2_STATE != 0 -> StylusSideButton.SIDE_2
    buttonState and SIDE_KEY_1_STATE != 0 -> StylusSideButton.SIDE_1
    else -> classify(toolType, buttonState, source)
  }
}
