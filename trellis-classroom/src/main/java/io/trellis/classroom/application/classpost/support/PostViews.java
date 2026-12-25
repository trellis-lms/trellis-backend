package io.trellis.classroom.application.classpost.support;

import io.trellis.classroom.application.classpost.mapper.ClassPostMapper;
import io.trellis.classroom.application.classpost.view.MyClassPostView;
import io.trellis.classroom.application.classpost.view.PublishedPostRecord;
import io.trellis.identity.api.UserDisplayNames;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Composes what a student reads of posts, with the authors' names from one batched lookup. */
@Service
@RequiredArgsConstructor
public class PostViews {
  private final UserDisplayNames displayNames;

  public List<MyClassPostView> viewsOf(
      final List<PublishedPostRecord> posts, final String className) {
    final Set<Long> authors =
        posts.stream().map(PublishedPostRecord::authorId).collect(Collectors.toSet());
    final Map<Long, String> names = displayNames.namesOf(authors);
    return posts.stream()
        .map(post -> ClassPostMapper.toMyClassPostView(post, className, names.get(post.authorId())))
        .toList();
  }
}
