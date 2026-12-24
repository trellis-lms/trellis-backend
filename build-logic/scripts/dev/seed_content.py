"""Sample question banks and exams of the `seed` command (made up, no real people or vendor data)."""

from __future__ import annotations

BANKS = {
    "english": ("Tiếng Anh 9 — Ôn thi vào lớp 10", "Tiếng Anh"),
    "math": ("Toán 11 — Đạo hàm và giới hạn", "Toán"),
    "web": ("Web cơ bản: HTML, CSS, JavaScript", "Tin học"),
}

PASSAGE = (
    "Read the text and answer the question.\n\n"
    "\"Every Saturday morning, the students of Lang Ha village meet by the river with gloves and large "
    "bags. Two years ago the bank was covered in plastic bottles and old fishing nets. Their teacher, "
    "Mrs. Lan, suggested a small experiment: clean fifty metres and see what happens. Neighbours soon "
    "joined them, and the village now collects rubbish twice a week. In spring, people noticed small "
    "fish near the steps for the first time in years.\"\n\n"
)

# Stands in the prompt of the picture question until the upload returns a ref.
PICTURE = "{picture}"


def _ids(texts, prefix):
    return [{"id": f"{prefix}{n}", "text": text} for n, text in enumerate(texts, 1)]


def _question(key, bank, kind, difficulty, topic, prompt, explanation, content, answer_key):
    return {
        "key": key,
        "bank": bank,
        "body": {
            "type": kind,
            "difficulty": difficulty,
            "subject": BANKS[bank][1],
            "topic": topic,
            "language": "en" if bank == "english" else "vi",
            "prompt": prompt,
            "explanation": explanation,
            "content": content,
            "answerKey": answer_key,
        },
    }


def single(key, bank, difficulty, topic, prompt, options, correct, explanation=""):
    return _question(key, bank, "SINGLE_CHOICE", difficulty, topic, prompt, explanation,
                     {"options": _ids(options, "o")}, {"correctOptionIds": [f"o{correct}"]})


def multiple(key, bank, difficulty, topic, prompt, options, correct, explanation=""):
    return _question(key, bank, "MULTIPLE_CHOICE", difficulty, topic, prompt, explanation,
                     {"options": _ids(options, "o")}, {"correctOptionIds": [f"o{n}" for n in correct]})


def true_false(key, bank, difficulty, topic, prompt, correct, explanation=""):
    return _question(key, bank, "TRUE_FALSE", difficulty, topic, prompt, explanation, {}, {"correct": correct})


def true_false_group(key, bank, difficulty, topic, prompt, statements, explanation=""):
    entries = _ids([text for text, _ in statements], "s")
    answers = [{"statementId": f"s{n}", "statementIsTrue": truth} for n, (_, truth) in enumerate(statements, 1)]
    return _question(key, bank, "TRUE_FALSE_GROUP", difficulty, topic, prompt, explanation,
                     {"statements": entries}, {"statementAnswers": answers})


def short(key, bank, difficulty, topic, prompt, answers, explanation=""):
    return _question(key, bank, "SHORT_ANSWER", difficulty, topic, prompt, explanation,
                     {}, {"acceptedAnswers": answers})


def pair(key, bank, difficulty, topic, prompt, pairs, explanation=""):
    left = _ids([a for a, _ in pairs], "l")
    right = _ids([b for _, b in pairs], "r")
    matches = [{"leftId": f"l{n}", "rightId": f"r{n}"} for n in range(1, len(pairs) + 1)]
    # Shown in reverse order, so the right column does not line up with the answer.
    return _question(key, bank, "PAIR", difficulty, topic, prompt, explanation,
                     {"leftEntries": left, "rightEntries": right[::-1]}, {"pairs": matches})


def ordering(key, bank, difficulty, topic, prompt, items, explanation=""):
    """`items` is in the correct order; they are shown rotated."""
    entries = _ids(items, "i")
    return _question(key, bank, "ORDERING", difficulty, topic, prompt, explanation,
                     {"items": entries[1:] + entries[:1]}, {"order": [e["id"] for e in entries]})


def essay(key, bank, difficulty, topic, prompt, explanation=""):
    return _question(key, bank, "ESSAY", difficulty, topic, prompt, explanation, {}, {})


QUESTIONS = [
    # English
    single("en-tense", "english", "EASY", "Present perfect", "She ____ in Da Nang since 2019.",
           ["lives", "has lived", "lived", "is living"], 2, "'Since' + mốc thời gian đi với hiện tại hoàn thành."),
    single("en-passive", "english", "MEDIUM", "Passive voice", "Choose the passive form of \"They built this bridge in 1998.\"",
           ["This bridge built in 1998.", "This bridge was built in 1998.", "This bridge has built in 1998.",
            "This bridge is building in 1998."], 2),
    single("en-read-main", "english", "MEDIUM", "Reading", PASSAGE + "What is the main idea of the text?",
           ["Fishing is popular in Lang Ha.", "A small clean-up grew into a village habit.",
            "Plastic bottles are expensive to recycle.", "Mrs. Lan moved to the river."], 2),
    true_false("en-read-tf", "english", "EASY", "Reading",
               PASSAGE + "True or false: the students started by cleaning the whole river bank.", False,
               "Họ bắt đầu với 50 mét."),
    short("en-read-short", "english", "MEDIUM", "Reading",
          PASSAGE + "What did people notice near the steps in spring? (two words)", ["small fish"]),
    multiple("en-conditional", "english", "HARD", "Conditionals", "Which sentences are correct?",
             ["If I had time, I would help you.", "If it rains, we will stay inside.",
              "If she studied, she will pass.", "If they had known, they would have come."], [1, 2, 4]),
    pair("en-vocab", "english", "EASY", "Vocabulary", "Match each word with its meaning.",
         [("pollution", "sự ô nhiễm"), ("volunteer", "tình nguyện viên"), ("habitat", "môi trường sống"),
          ("rubbish", "rác thải")]),
    ordering("en-order", "english", "MEDIUM", "Word order", "Put the parts in order to make a sentence.",
             ["My sister", "has never", "been to", "Ha Long Bay."]),
    true_false_group("en-grammar-tf", "english", "MEDIUM", "Grammar", "Đúng hay sai?",
                     [("'Fewer' dùng với danh từ đếm được.", True), ("'Since' đi với một khoảng thời gian.", False),
                      ("Sau 'enjoy' là động từ thêm -ing.", True)]),
    essay("en-essay", "english", "HARD", "Writing",
          "Write a paragraph of 100–120 words about what you can do to protect the environment around your school."),
    short("en-word-form", "english", "HARD", "Word formation",
          "Give the correct form of the word: The air in the city is badly ____ (POLLUTE).", ["polluted"]),
    # Maths
    single("ma-power", "math", "EASY", "Đạo hàm", "Đạo hàm của $f(x) = x^3$ là:",
           ["$3x^2$", "$x^2$", "$3x$", "$\\dfrac{x^4}{4}$"], 1, "$(x^n)' = n x^{n-1}$."),
    single("ma-limit", "math", "MEDIUM", "Giới hạn", "Tính $\\lim_{x \\to 2} \\dfrac{x^2 - 4}{x - 2}$.",
           ["$0$", "$2$", "$4$", "Không tồn tại"], 3, "Rút gọn thành $x + 2$ rồi thay $x = 2$."),
    short("ma-value", "math", "MEDIUM", "Đạo hàm", "Cho $f(x) = 2x^2 - 3x + 1$. Tính $f'(2)$.", ["5"]),
    true_false("ma-sin", "math", "EASY", "Đạo hàm", "Đạo hàm của $\\sin x$ là $-\\cos x$.", False,
               "$(\\sin x)' = \\cos x$."),
    multiple("ma-increasing", "math", "HARD", "Tính đơn điệu", "Hàm số nào đồng biến trên $\\mathbb{R}$?",
             ["$y = x^3 + x$", "$y = 2x - 7$", "$y = x^2$", "$y = -x^3$"], [1, 2]),
    pair("ma-pairs", "math", "MEDIUM", "Đạo hàm", "Ghép mỗi hàm số với đạo hàm của nó.",
         [("$\\sqrt{x}$", "$\\dfrac{1}{2\\sqrt{x}}$"), ("$\\dfrac{1}{x}$", "$-\\dfrac{1}{x^2}$"),
          ("$\\cos x$", "$-\\sin x$"), ("$\\tan x$", "$\\dfrac{1}{\\cos^2 x}$")]),
    ordering("ma-steps", "math", "MEDIUM", "Phương trình tiếp tuyến",
             "Sắp xếp các bước viết phương trình tiếp tuyến của $y = f(x)$ tại $x_0$.",
             ["Tính $y_0 = f(x_0)$", "Tìm đạo hàm $f'(x)$", "Tính hệ số góc $k = f'(x_0)$",
              "Viết $y = k(x - x_0) + y_0$"]),
    true_false_group("ma-group", "math", "HARD", "Cực trị", "Cho $y = x^3 - 3x$. Xét tính đúng sai.",
                     [("$y' = 3x^2 - 3$", True), ("Hàm số đạt cực đại tại $x = -1$", True),
                      ("Hàm số đồng biến trên $(-1; 1)$", False)]),
    essay("ma-essay", "math", "HARD", "Ứng dụng đạo hàm",
          "Một hộp không nắp được gấp từ tấm bìa vuông cạnh $12$ cm bằng cách cắt bốn góc hình vuông cạnh $x$. "
          "Tìm $x$ để thể tích hộp lớn nhất. Trình bày đầy đủ lời giải."),
    # Web
    single("we-heading", "web", "EASY", "HTML", "Thẻ nào dùng cho tiêu đề quan trọng nhất của trang?",
           ["<title>", "<h1>", "<header>", "<strong>"], 2),
    multiple("we-semantic", "web", "MEDIUM", "HTML", "Những thẻ nào là thẻ ngữ nghĩa?",
             ["<nav>", "<div>", "<article>", "<span>"], [1, 3]),
    true_false("we-css-id", "web", "EASY", "CSS", "Một id chỉ nên dùng cho một phần tử trong trang.", True),
    short("we-const", "web", "EASY", "JavaScript",
          "Từ khoá nào khai báo một biến không gán lại được trong JavaScript?", ["const"]),
    ordering("we-request", "web", "HARD", "HTTP", "Sắp xếp các bước khi mở một trang web.",
             ["Phân giải tên miền (DNS)", "Mở kết nối đến máy chủ", "Gửi yêu cầu HTTP", "Nhận HTML và dựng trang"]),
    pair("we-status", "web", "MEDIUM", "HTTP", "Ghép mã trạng thái với ý nghĩa.",
         [("200", "Thành công"), ("404", "Không tìm thấy"), ("401", "Chưa xác thực"), ("500", "Lỗi máy chủ")]),
    single("we-box", "web", "MEDIUM", "CSS",
           PICTURE + "\n\nTrong hình mô hình hộp CSS, vùng nào là padding?",
           ["Vùng ngoài cùng màu cam", "Viền màu vàng", "Vùng màu xanh lá", "Vùng trong cùng màu xanh dương"], 3,
           "Từ ngoài vào: margin, border, padding, content."),
    essay("we-essay", "web", "MEDIUM", "Thiết kế", "Vì sao trang web nên hiển thị tốt trên điện thoại? Nêu hai ví dụ."),
]


def _section(title, keys, points):
    return {"title": title, "items": [(key, points) for key in keys]}


def _keys(bank):
    return [q["key"] for q in QUESTIONS if q["bank"] == bank and q["body"]["prompt"].find(PICTURE) < 0]


EXAMS = [
    {
        "title": "Đề kiểm tra giữa kỳ Tiếng Anh 9",
        "bank": "english",
        "description": "Thời gian làm bài: 45 phút. Phần B là bài đọc hiểu về việc dọn sạch bờ sông.",
        "sections": [
            _section("A. Grammar and vocabulary", ["en-tense", "en-passive", "en-vocab", "en-order"], 1),
            _section("B. Reading: the river clean-up", ["en-read-main", "en-read-tf", "en-read-short"], 2),
        ],
    },
    {
        "title": "Bài viết: Môi trường quanh em",
        "bank": "english",
        "description": "Viết tay hoặc gõ trực tiếp. Cô chấm theo ý, từ vựng và ngữ pháp.",
        "essayRubricLabel": "Ý tưởng, từ vựng, ngữ pháp, liên kết",
        "sections": [
            _section("Khởi động", ["en-vocab", "en-word-form"], 1),
            _section("Writing", ["en-essay"], 6),
        ],
    },
    {
        "title": "Đề ôn tổng hợp cuối kỳ Tiếng Anh",
        "bank": "english",
        "description": "Đề dài, ôn lại toàn bộ học kỳ và một số câu Toán, Tin học cho buổi thi thử.",
        "essayRubricLabel": "Chấm theo ý và cách trình bày",
        "sections": [
            _section("Tiếng Anh", _keys("english"), 0.5),
            _section("Toán", _keys("math"), 0.5),
            _section("Tin học", _keys("web"), 0.25),
        ],
    },
    {
        "title": "Ôn tập chương Đạo hàm",
        "bank": "math",
        "description": "Được dùng máy tính cầm tay. Câu tự luận trình bày đủ các bước.",
        "essayRubricLabel": "Lập hàm, khảo sát, kết luận",
        "sections": [
            _section("Trắc nghiệm", ["ma-power", "ma-limit", "ma-sin", "ma-increasing", "ma-group"], 1),
            _section("Trả lời ngắn và ghép", ["ma-value", "ma-pairs", "ma-steps"], 1),
            _section("Tự luận", ["ma-essay"], 2),
        ],
    },
    {
        "title": "Web cơ bản: mô hình hộp và HTML",
        "bank": "web",
        "description": "Bài kiểm tra ngắn sau buổi CSS đầu tiên.",
        "sections": [_section("Câu hỏi", ["we-box", "we-heading", "we-semantic", "we-css-id", "we-status"], 2)],
    },
]
