package io.trellis.learningcontent.api.dto;

/** How a browser that can translate on the device gets a translation nobody has stored yet. */
public enum OnDeviceRoute {
  /** On the device, and from the server when the device cannot. */
  ON_DEVICE_THEN_SERVER,
  ON_DEVICE_ONLY,
  SERVER_ONLY
}
