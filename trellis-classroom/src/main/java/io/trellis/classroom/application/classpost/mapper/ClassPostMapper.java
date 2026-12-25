package io.trellis.classroom.application.classpost.mapper;

import io.trellis.classroom.application.classpost.view.ClassPostView;
import io.trellis.classroom.application.classpost.view.MyClassPostView;
import io.trellis.classroom.application.classpost.view.PublishedPostRecord;
import io.trellis.classroom.domain.classpost.model.ClassPost;

public final class ClassPostMapper {
  private ClassPostMapper() {}

  public static ClassPostView toClassPostView(final ClassPost post) {
    return new ClassPostView(
        post.id().toString(),
        post.classId().toString(),
        post.title(),
        post.body(),
        post.state(),
        post.isPinned(),
        post.publishedAt(),
        post.editedAt(),
        post.createdAt(),
        post.updatedAt(),
        post.version());
  }

  public static PublishedPostRecord toPublishedPostRecord(final ClassPost post) {
    return new PublishedPostRecord(
        post.id(),
        post.classId(),
        post.authorId(),
        post.title(),
        post.body(),
        post.isPinned(),
        post.publishedAt(),
        post.editedAt());
  }

  public static MyClassPostView toMyClassPostView(
      final PublishedPostRecord post, final String className, final String authorName) {
    return new MyClassPostView(
        post.id().toString(),
        post.classId().toString(),
        className,
        authorName,
        post.title(),
        post.body(),
        post.pinned(),
        post.publishedAt(),
        post.editedAt());
  }
}
