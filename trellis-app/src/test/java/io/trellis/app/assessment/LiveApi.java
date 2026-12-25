package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.entry;
import static io.trellis.app.assessment.AssessmentApi.exam;
import static io.trellis.app.assessment.AssessmentApi.question;
import static io.trellis.app.assessment.AssessmentApi.written;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.val;
import tools.jackson.databind.JsonNode;

/** Drives a live room over HTTP and the socket; assertions stay in the tests. */
final class LiveApi implements AutoCloseable {
  static final String LIVE = "/api/live-challenges";
  static final String MINE = "/api/me/live-challenges";
  static final String EXPLANATION = "because-of-the-marker";

  private final RoundApi classes;
  private final MutableClock clock;
  private final int port;
  private final List<LiveClient> clients = new ArrayList<>();

  final Person teacher;
  final String classId;

  LiveApi(
      final TestApiClient http,
      final IdentityFixtures identities,
      final int port,
      final MutableClock clock)
      throws Exception {
    this.classes = new RoundApi(http, identities, port);
    this.clock = clock;
    this.port = port;
    this.teacher = classes.teacher();
    this.classId = classes.createClass(teacher, "Live class");
  }

  Person student() throws Exception {
    val student = classes.student();
    classes.join(teacher, classId, student);
    return student;
  }

  Person outsider() {
    return classes.student();
  }

  Person anotherTeacher() {
    return classes.teacher();
  }

  /** Single choice (A), multiple choice (A and C), true/false (true) and an essay. */
  String mixedExam() throws Exception {
    val single =
        explained(
            question(
                "SINGLE_CHOICE",
                "Pick one",
                Map.of("options", List.of(entry("A", "Alpha"), entry("B", "Beta"))),
                Map.of("correctOptionIds", List.of("A"))));
    val multiple =
        question(
            "MULTIPLE_CHOICE",
            "Pick two",
            Map.of(
                "options", List.of(entry("A", "Alpha"), entry("B", "Beta"), entry("C", "Gamma"))),
            Map.of("correctOptionIds", List.of("A", "C")));
    val truth = question("TRUE_FALSE", "Water is wet", Map.of(), Map.of("correct", true));
    val body =
        new HashMap<>(
            exam(
                "Live quiz",
                written(1, single),
                written(1, multiple),
                written(1, truth),
                written(1, AssessmentApi.essay("Explain"))));
    body.put("essayRubricLabel", "Essay");
    return createExam(body);
  }

  String createExam(final Map<String, Object> body) throws Exception {
    return classes
        .json(classes.post(teacher, AssessmentApi.EXAMS, body), 201)
        .path("id")
        .asString();
  }

  RoundApi http() {
    return classes;
  }

  Map<String, Object> request(final String examId, final boolean speed, final boolean board) {
    return Map.of(
        "classId",
        classId,
        "examId",
        examId,
        "settings",
        Map.of("secondsPerQuestion", 20, "speedPoints", speed, "showLeaderboard", board));
  }

  String createRoom(final String examId) throws Exception {
    return createRoom(request(examId, true, true));
  }

  String createRoom(final Map<String, Object> request) throws Exception {
    return classes.json(classes.post(teacher, LIVE, request), 201).path("id").asString();
  }

  String ticket(final Person person, final String roomId) throws Exception {
    return classes
        .json(classes.post(person, LIVE + "/" + roomId + "/tickets", null), 200)
        .path("ticket")
        .asString();
  }

  /** Connects and returns once the first snapshot is in. */
  LiveClient enter(final Person person, final String roomId) throws Exception {
    val client = connect(roomId, ticket(person, roomId), LiveClient.ORIGIN);
    client.await("room.snapshot");
    return client;
  }

  LiveClient connect(final String roomId, final String ticket, final String origin)
      throws Exception {
    val client = LiveClient.connect(port, roomId, ticket, origin);
    clients.add(client);
    return client;
  }

  void start(final LiveClient host, final int position) throws Exception {
    host(
        host,
        position == 0 ? "host.start" : "host.next",
        position == 0 ? "LOBBY" : "REVEAL",
        position);
  }

  void host(final LiveClient host, final String command, final String phase, final int position)
      throws Exception {
    host.send(command, Map.of("phase", phase, "position", position));
  }

  /** Moves to the next question and lets the reading time pass. */
  void open(final LiveClient host, final int position, final LiveClient... players)
      throws Exception {
    start(host, position - 1);
    host.await("question.prepare");
    clock.advance(Duration.ofSeconds(3));
    host.await("question.open");
    for (final LiveClient player : players) {
      player.await("question.open");
    }
  }

  static void answer(final LiveClient player, final int position, final String... choices)
      throws Exception {
    val data = new HashMap<String, Object>();
    data.put("position", position);
    data.put("choices", List.of(choices));
    player.send("answer", data);
  }

  JsonNode read(final Person person, final String path) throws Exception {
    return classes.json(classes.get(person, path), 200);
  }

  private static Map<String, Object> explained(final Map<String, Object> question) {
    val explained = new HashMap<>(question);
    explained.put("explanation", EXPLANATION);
    return explained;
  }

  @Override
  public void close() {
    clients.forEach(LiveClient::close);
  }
}
