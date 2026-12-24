package io.trellis.platform.media.error;

/** Exception and precondition messages of the media feature. */
public final class MediaMessages {
  public static final String MEDIA_NOT_FOUND = "Picture %s not found";
  public static final String MEDIA_REF_NOT_FOUND =
      "The text shows picture %s, which is not available";
  public static final String MEDIA_TOO_LARGE = "A picture may be at most %s bytes";
  public static final String MEDIA_TYPE_NOT_ALLOWED =
      "Only PNG, JPEG, WebP and GIF pictures are accepted";
  public static final String MEDIA_UPLOAD_INCOMPLETE =
      "Picture %s has not been uploaded to storage yet";
  public static final String MEDIA_STORAGE_UNAVAILABLE = "Picture storage is unavailable";
  public static final String MEDIA_STORAGE_NOT_CONFIGURED =
      "Picture storage is not configured: set trellis.storage.s3.*";
  public static final String STORAGE_HTTP_STATUS = "Storage answered HTTP %s";
  public static final String OWNER_REQUIRED = "Only a signed-in account can own pictures";

  private MediaMessages() {}

  /** Labels of the fields and arguments the messages above name. */
  public static final class Fields {
    public static final String OWNER_MODULE = "owner module";
    public static final String OWNER_TYPE = "owner type";
    public static final String OWNER_ID = "owner id";
    public static final String MEDIA = "media";
    public static final String CONTENT_TYPE = "contentType";
    public static final String SIZE_BYTES = "sizeBytes";

    private Fields() {}
  }
}
