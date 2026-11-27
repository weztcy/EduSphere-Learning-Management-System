"""Exercise the populated deployment through PostgreSQL, HTTP, and Chromium."""

import csv
import json
from io import StringIO
from pathlib import Path

import pymupdf
from PIL import Image, ImageOps
from playwright.sync_api import expect, sync_playwright
from seed_operational import ACCOUNT_FILE, ORIGIN, ROOT, key, run, sql

REPORT = ROOT / "data" / "operational-verification"
TITLE = "Excel untuk Rekonsiliasi Stok"
COURSE = key("course", TITLE)


def db_json(query):
    return json.loads(sql(query, "edusphere"))


def observe(page, errors, server_errors):
    page.on("pageerror", lambda error: errors.append(str(error)))

    def check_response(response):
        if response.url.startswith(ORIGIN + "/") and response.status >= 500:
            server_errors.append((response.status, response.url))

    page.on("response", check_response)


def get(request, route, status=200, **kwargs):
    response = request.get(ORIGIN + "/api" + route, **kwargs)
    assert response.status == status, (route, response.status, response.text()[:300])
    return response


def csv_rows(response):
    assert "text/csv" in response.headers["content-type"]
    return list(csv.DictReader(StringIO(response.body().decode("utf-8-sig"))))


def visit(page, route, selector):
    response = page.goto(ORIGIN + route, wait_until="domcontentloaded")
    assert response and response.ok
    expect(page.locator(selector).first).to_be_visible()


def tab(page, label, selector):
    page.locator(".page-tabs").get_by_role("button", name=label, exact=True).click()
    expect(page.locator(selector).first).to_be_visible()


def next_page(page):
    page.locator(".pager").get_by_role("button", name="Berikutnya").click()
    expect(page.locator(".pager")).to_contain_text("Halaman 2 dari")


def login(browser, role, account, errors, server_errors):
    context = browser.new_context()
    page = context.new_page()
    observe(page, errors, server_errors)
    visit(page, "/login", ".auth-form input[type=email]")
    page.locator(".auth-form input[type=email]").fill(account["email"])
    page.locator(".auth-form input[type=password]").fill(account["password"])
    page.locator(
        ".auth-form button[type=submit], .auth-form form > button"
    ).first.click()
    expect(page).to_have_url(ORIGIN + "/dashboard")
    expect(page.locator(".stats-grid .stat-card")).to_have_count(4)
    assert get(context.request, "/users/me").json()["role"] == role
    return context, page


def public(browser, results, errors, server_errors):
    context = browser.new_context()
    page = context.new_page()
    observe(page, errors, server_errors)
    visit(page, "/", ".course-card")
    expect(page).to_have_url(ORIGIN + "/catalog")
    expect(page.locator(".course-card")).to_have_count(9)
    initial = page.locator(".course-card .course-title").first.inner_text()
    next_page(page)
    expect(page.locator(".course-card .course-title").first).not_to_have_text(initial)
    page.get_by_role("button", name="Data & Analitik", exact=True).click()
    category = next(
        c
        for c in get(context.request, "/categories").json()
        if c["name"] == "Data & Analitik"
    )
    category_total = get(
        context.request, "/courses", params={"category": category["id"]}
    ).json()["total"]
    assert category_total >= 5
    expect(page.locator(".course-card")).to_have_count(category_total)
    page.get_by_role("textbox", name="Cari kursus").fill("Rekonsiliasi Stok")
    page.get_by_label("Urutkan kursus").select_option("relevance")
    page.get_by_role("button", name="Cari kursus", exact=True).click()
    expect(page.locator(".course-card")).to_have_count(1)
    expect(page.locator(".course-card .course-title")).to_have_text(TITLE)
    expect(page.locator(".course-card img")).to_have_js_property("complete", True)
    assert page.locator(".course-card img").evaluate("(img) => img.naturalWidth") > 0
    visit(page, "/courses/" + COURSE, ".course-page-title, main h1")
    expect(page.get_by_role("heading", name=TITLE)).to_be_visible()
    expect(page.get_by_role("heading", name="Kurikulum pembelajaran")).to_be_visible()
    expect(page.get_by_text("Lembar kerja penelaahan", exact=True)).to_be_visible()
    catalog = get(context.request, "/courses", params={"size": 50}).json()
    second = get(context.request, "/courses", params={"size": 50, "page": 2}).json()
    items = catalog["items"] + second["items"]
    assert len({c["id"] for c in items}) == catalog["total"]
    assert (
        get(context.request, "/courses", params={"q": "tidak ada kursus zxq72"}).json()[
            "total"
        ]
        == 0
    )
    for item in items:
        if item["thumbnail_id"]:
            response = get(context.request, "/files/" + item["thumbnail_id"])
            assert response.headers["content-type"] == "image/jpeg"
            assert response.body().startswith(b"\xff\xd8\xff")
    locked = get(
        context.request,
        "/courses/" + key("course", "Peramalan Permintaan untuk Ritel"),
        404,
    )
    assert locked.json()["message"]
    assert get(context.request, "/learning/" + COURSE, 401).json()["message"]
    for route, heading in [
        ("/login", "Selamat datang kembali."),
        ("/register", "Perjalanan hebat dimulai di sini."),
        ("/forgot", "Lupa kata sandi?"),
        ("/reset", "Buat kata sandi baru."),
        ("/verify-email", "Verifikasi email Anda."),
        ("/about", "Belajar. Bertumbuh. Melampaui batas."),
        ("/rute-tidak-tersedia", "Halaman tidak ditemukan."),
    ]:
        visit(page, route, "main h1")
        expect(
            page.get_by_role("heading", name=heading, exact=True).first
        ).to_be_visible()
        if route not in ("/about", "/rute-tidak-tersedia"):
            expect(page.locator(".auth-form form")).to_be_visible()
    visit(page, "/dashboard", ".auth-form input")
    assert "/login?next=" in page.url
    revoked = db_json(
        "SELECT to_json(code) FROM certificates WHERE status='REVOKED' ORDER BY id LIMIT 1;"
    )
    visit(page, "/verify", ".verification-panel form")
    page.get_by_label("Kode verifikasi").fill(revoked)
    page.get_by_role("button", name="Verifikasi", exact=True).click()
    expect(page.get_by_text("Sertifikat ini telah dibatalkan.")).to_be_visible()
    assert get(context.request, "/certificates/verify/EDU-INVALID", 404).json()[
        "message"
    ]
    results["public"] = {
        "courses": catalog["total"],
        "thumbnails_checked": sum(bool(c["thumbnail_id"]) for c in items),
        "search": True,
        "category": True,
        "pagination": True,
        "course_detail": True,
        "account_routes": 5,
        "verify_revoked": True,
    }
    context.close()


def learner(context, page, results):
    expect(page.get_by_role("heading", name="Agenda belajar")).to_be_visible()
    dash = get(context.request, "/dashboard").json()
    assert (
        dash["stats"]["Kursus aktif"] > 0
        and dash["stats"]["Kursus selesai"] > 0
        and dash["deadlines"]
    )
    visit(page, "/my-courses", ".course-card")
    assert page.locator(".course-card").count() >= 10
    visit(page, "/learn/" + COURSE, ".lesson-content")
    room = get(context.request, "/learning/" + COURSE).json()
    assert room["summary"]["eligible"] and room["summary"]["progress"] == 100
    grades = room["summary"]["grades"]
    calculated = sum(g["weight"] * g["score"] for g in grades) / sum(
        g["weight"] for g in grades
    )
    assert abs(calculated - room["summary"]["final_score"]) < 0.001
    for title in (
        "Kasus dan batas keputusan",
        "Lembar kerja penelaahan",
        "Briefing kasus",
        "Ringkasan langkah kerja",
        "Uji skenario pembanding",
        "Rujukan lintas topik",
    ):
        page.locator(".learning-columns aside").get_by_role(
            "button", name=title
        ).click()
        expect(page.locator(".lesson-content h2")).to_have_text(title)
    expect(page.get_by_role("link", name="Buka sumber pembelajaran")).to_have_attribute(
        "href", room["modules"][1]["lessons"][2]["url"]
    )
    page.locator(".learning-columns aside").get_by_role(
        "button", name="Briefing kasus"
    ).click()
    expect(page.locator("video")).to_be_visible()
    page.wait_for_function("document.querySelector('video').readyState >= 1")
    assert page.locator("video").evaluate("(video) => video.duration") >= 15
    page.locator(".learning-columns aside").get_by_role(
        "button", name="Lembar kerja penelaahan"
    ).click()
    expect(page.locator("iframe[title='Dokumen pelajaran']")).to_be_visible()
    assets = {}
    for lesson in [
        l for m in room["modules"] for l in m["lessons"] if l.get("file_id")
    ]:
        response = get(context.request, "/files/" + lesson["file_id"])
        if lesson["kind"] in ("DOCUMENT", "PRESENTATION"):
            assert response.headers["content-type"] == "application/pdf"
            assets[lesson["kind"]] = response.body()
            assert (
                get(
                    page.context.request,
                    "/files/" + lesson["file_id"] + "?download=true",
                )
                .headers["content-disposition"]
                .startswith("attachment")
            )
    tab(page, "Evaluasi", ".attempt-row")
    expect(
        page.get_by_role("heading", name="Ujian penerapan dan keputusan")
    ).to_be_visible()
    page.get_by_role("button", name="Lihat hasil").first.click()
    expect(page.get_by_role("dialog").locator("h3").first).to_be_visible()
    page.get_by_role("dialog").get_by_role(
        "button", name="Tutup hasil", exact=True
    ).click()
    tab(page, "Tugas", ".grade-feedback")
    expect(page.get_by_role("link", name="Unduh lampiran instruksi")).to_be_visible()
    tab(page, "Diskusi", ".discussion-thread")
    expect(page.get_by_role("heading", name="Ruang diskusi")).to_be_visible()
    tab(page, "Nilai", "tbody tr")
    expect(page.locator("tbody tr")).to_have_count(3)
    assert (
        len(get(context.request, "/courses/" + COURSE + "/discussions").json()["items"])
        >= 3
    )
    visit(page, "/certificates", ".certificate-card")
    certificate = get(context.request, "/certificates").json()[0]
    assert certificate["status"] == "VALID"
    response = get(context.request, "/certificates/" + certificate["id"] + "/download")
    assets["CERTIFICATE"] = response.body()
    visit(page, "/verify?code=" + certificate["code"], ".verified-result")
    expect(page.get_by_text("Sertifikat ini valid.")).to_be_visible()
    visit(page, "/notifications", ".notification-item")
    assert get(context.request, "/notifications").json()["total"] > 20
    next_page(page)
    visit(page, "/profile", ".form-stack input")
    assert page.locator("main textarea").input_value()
    visit(page, "/transactions", ".empty-state")
    assert get(context.request, "/payments").json()["enabled"] is False
    assert get(context.request, "/admin/users", 403).json()["message"]
    upcoming = dash["deadlines"][0]
    visit(page, "/learn/" + upcoming["course_id"], ".lesson-content")
    tab(page, "Tugas", "main form")
    expect(
        page.locator("main form").get_by_role("button", name="Kirim tugas")
    ).to_be_visible()
    results["student"] = {
        "learning_tabs": 5,
        "progress": room["summary"]["progress"],
        "weighted_score": calculated,
        "deadlines": len(dash["deadlines"]),
        "notification_pages": True,
        "certificate_verification": True,
        "submission_form": True,
    }
    return assets


def instructor(context, page, results):
    visit(page, "/my-courses", ".course-card")
    expect(page.locator(".course-card")).to_have_count(20)
    next_page(page)
    visit(page, "/manage/new", "main form input")
    expect(page.get_by_role("heading", name="Informasi kursus")).to_be_visible()
    visit(page, "/manage/" + COURSE, "main .thumbnail-preview")
    expect(page.get_by_label("Judul kursus")).to_have_value(TITLE)
    catalog_total = get(context.request, "/courses").json()["total"]
    expect(page.locator("select[multiple] option")).to_have_count(catalog_total - 1)
    tab(page, "Kurikulum", ".editor-lesson-row")
    expect(page.locator(".editor-lesson-row")).to_have_count(6)
    page.get_by_role("button", name="Edit", exact=True).first.click()
    expect(page.get_by_role("dialog").get_by_label("Judul pelajaran")).to_have_value(
        "Kasus dan batas keputusan"
    )
    page.get_by_role("button", name="Batal", exact=True).click()
    for label, create, count in (
        ("Evaluasi", "Buat evaluasi", 2),
        ("Tugas", "Buat tugas", 1),
    ):
        tab(page, label, ".editor-lesson-row")
        expect(page.locator(".editor-lesson-row")).to_have_count(count)
        page.get_by_role("button", name=create, exact=True).click()
        expect(
            page.get_by_role("dialog").get_by_label("Judul", exact=True)
        ).to_be_visible()
        page.get_by_role("button", name="Batal", exact=True).click()
    tab(page, "Penilaian", "main .section-heading, main h3")
    queue = get(context.request, "/courses/" + COURSE + "/review-queue").json()
    assert queue["attempts"] and queue["submissions"]
    page.get_by_role("button", name="Beri nilai", exact=True).first.wait_for()
    page.get_by_role("button", name="Beri nilai", exact=True).first.click()
    expect(page.get_by_role("dialog").locator("input[type=number]")).to_be_visible()
    page.get_by_label("Tutup penilaian").click()
    tab(page, "Peserta", "main table tbody tr")
    data = get(context.request, "/courses/" + COURSE + "/analytics").json()
    database = db_json(
        f"SELECT row_to_json(x) FROM (SELECT count(*) AS total, count(*) FILTER (WHERE status='COMPLETED') "
        f"AS completed FROM enrollments WHERE course_id='{COURSE}') x;"
    )
    assert (
        data["total"] == database["total"]
        and data["completed"] == database["completed"]
    )
    assert data["completion_rate"] == int(100 * data["completed"] / data["total"] + 0.5)
    assert sum(r["total"] for r in data["by_status"]) == data["total"]
    assert data["recent_activity"] and 0 < data["average_score"] < 100
    expect(page.locator("main .stats-grid .stat-card strong")).to_have_text(
        [
            str(data["total"]),
            str(data["completed"]),
            f"{data['completion_rate']}%",
            f"{data['average_score']:.1f}",
        ]
    )
    next_page(page)
    csv_data = csv_rows(
        get(context.request, "/courses/" + COURSE + "/analytics?csv=true")
    )
    assert len(csv_data) == data["total"]
    tab(page, "Diskusi", "main h3")
    visit(page, "/notifications", ".notification-item")
    visit(page, "/profile", "main form input")
    results["instructor"] = {
        "manage_tabs": 7,
        "participants": data["total"],
        "completion_rate": data["completion_rate"],
        "average_score": data["average_score"],
        "analytics_csv": len(csv_data),
        "participant_pagination": True,
    }


def admin(context, page, results):
    dash = get(context.request, "/dashboard").json()
    assert dash["stats"]["Pengguna"] > 600 and dash["stats"]["Perlu review"] >= 3
    visit(page, "/admin", "tbody tr")
    expect(page.locator("tbody tr")).to_have_count(20)
    next_page(page)
    page.locator("main input").first.fill("Nisa Rahayu")
    page.get_by_role("button", name="Cari", exact=True).click()
    expect(page.locator("tbody tr")).to_have_count(1)
    expect(page.locator("tbody tr")).to_contain_text("Nisa Rahayu")
    page.get_by_role("button", name="Tambah pengguna").click()
    expect(page.get_by_role("dialog").get_by_label("Email", exact=True)).to_be_visible()
    page.get_by_role("dialog").get_by_role(
        "button", name="Tutup formulir", exact=True
    ).click()
    for label in ("Kursus", "Kategori", "Sertifikat", "Laporan", "Audit"):
        tab(page, label, "tbody tr")
        assert page.locator("tbody tr").count() > 0
        if label == "Sertifikat":
            next_page(page)
    starter_courses = db_json("""
        SELECT json_agg(row_to_json(item) ORDER BY item.title)
        FROM (
          SELECT c.id,c.title,count(e.id) AS enrollments
          FROM courses c JOIN assignments a ON a.course_id=c.id AND NOT a.required AND a.weight=0
          JOIN enrollment_items i ON i.item_id=a.id AND i.kind='ASSIGNMENT'
          JOIN enrollments e ON e.id=i.enrollment_id AND e.course_id=c.id
          GROUP BY c.id
        ) item;
    """)
    assert len(starter_courses) == 6 and all(
        c["enrollments"] >= 20 for c in starter_courses
    )
    for course in starter_courses:
        data = get(context.request, "/learning/" + course["id"]).json()
        assert (
            data["assignments"][0]["attachment_id"]
            and len(data["modules"][0]["lessons"]) >= 3
        )
        assert (
            get(context.request, "/courses/" + course["id"] + "/discussions").json()[
                "total"
            ]
            >= 3
        )
    admin_courses = get(context.request, "/instructor/courses").json()
    total_certs = db_json("SELECT to_json(count(*)) FROM certificates;")
    seen = set()
    for number in range(1, (total_certs + 19) // 20 + 1):
        certificates = get(
            context.request, "/admin/certificates", params={"page": number}
        ).json()
        assert certificates["total"] == total_certs
        seen.update(c["id"] for c in certificates["items"])
    assert len(seen) == total_certs
    tab(page, "Laporan", "tbody tr")
    course_select = page.locator("main form select").first
    expect(course_select.locator("option")).to_have_count(admin_courses["total"] + 1)
    course_select.select_option(COURSE)
    page.locator("main form select").nth(2).select_option("COMPLETED")
    page.get_by_role("button", name="Terapkan filter").click()
    expect(page.locator("tbody tr").first).to_contain_text(TITLE)
    filters = {
        "course": COURSE,
        "status": "COMPLETED",
        "category": get(context.request, "/courses/" + COURSE).json()["category_id"],
    }
    report = get(context.request, "/admin/reports", params=filters).json()
    export = csv_rows(
        get(context.request, "/admin/reports", params={**filters, "csv": "true"})
    )
    assert report["total"] == len(export) > 20
    assert all(r["Kursus"] == TITLE and r["Status"] == "COMPLETED" for r in export)
    recent = get(
        context.request,
        "/admin/reports",
        params={**filters, "from": export[len(export) // 2]["Tanggal"]},
    ).json()
    assert 0 < recent["total"] < report["total"]
    assert (
        get(
            context.request, "/admin/reports", params={**filters, "user": "Nisa Rahayu"}
        ).json()["total"]
        == 1
    )
    tab(page, "Moderasi", "main h3")
    reports = get(context.request, "/admin/moderation").json()
    assert {r["status"] for r in reports} == {"OPEN", "RESOLVED"}
    tab(page, "Pengaturan", "main input[type=checkbox]")
    expect(page.locator("main input[type=checkbox]")).to_be_checked()
    tab(page, "Transaksi", "main .notice")
    expect(page.get_by_text("Belum ada transaksi.", exact=False)).to_be_visible()
    starter = starter_courses[0]
    visit(page, "/manage/" + starter["id"], "main form input")
    tab(page, "Tugas", ".editor-lesson-row")
    expect(page.locator(".editor-lesson-row strong")).to_contain_text("Latihan pilihan")
    visit(page, "/notifications", ".notification-item")
    visit(page, "/profile", "main form input")
    results["admin"] = {
        "tabs": 9,
        "certificate_ids_paginated": len(seen),
        "moderation_cases": len(reports),
        "starter_courses_checked": len(starter_courses),
        "filtered_report_csv": len(export),
        "report_date_and_user_filters": True,
    }


def render_review(assets):
    rendered = []
    for kind, payload in assets.items():
        with pymupdf.open(stream=payload, filetype="pdf") as pdf:
            assert len(pdf) == (3 if kind == "PRESENTATION" else 1)
            for page in pdf:
                assert len(page.get_text().strip()) > 100
                pixmap = page.get_pixmap()
                image = Image.frombytes(
                    "RGB", (pixmap.width, pixmap.height), pixmap.samples
                )
                rendered.append(ImageOps.contain(image, (400, 415)))
    review = Image.new("RGB", (1240, 880), "#E1E6EB")
    for index, image in enumerate(rendered):
        review.paste(image, (10 + index % 3 * 413, 10 + index // 3 * 435))
    review.save(REPORT / "preview-materi.png")


def main():
    REPORT.mkdir(parents=True, exist_ok=True)
    accounts = json.loads(ACCOUNT_FILE.read_text(encoding="utf-8"))
    errors = []
    server_errors = []
    summary = {}
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch()
        public(browser, summary, errors, server_errors)
        for role, test in (
            ("STUDENT", learner),
            ("INSTRUCTOR", instructor),
            ("ADMIN", admin),
        ):
            context, page = login(browser, role, accounts[role], errors, server_errors)
            try:
                outcome = test(context, page, summary)
                if role == "STUDENT":
                    render_review(outcome)
            finally:
                response = context.request.post(
                    ORIGIN + "/api/auth/logout", headers={"X-EduSphere": "1"}
                )
                context.close()
                assert response.ok
        mobile = browser.new_page(
            viewport={"width": 390, "height": 844}, is_mobile=True, has_touch=True
        )
        observe(mobile, errors, server_errors)
        visit(mobile, "/catalog", ".course-card")
        assert mobile.evaluate(
            "document.documentElement.scrollWidth <= window.innerWidth"
        )
        mobile.screenshot(path=REPORT / "katalog-mobile.png", animations="disabled")
        summary["mobile_width"] = 390
        browser.close()
    assert not errors, errors
    assert not server_errors, server_errors
    metadata = db_json("SELECT json_object_agg(id,size) FROM files;")
    physical = (
        run(
            "exec",
            "-T",
            "backend",
            "sh",
            "-c",
            'find /app/data/files -maxdepth 1 -type f -exec stat -c "%n %s" {} +',
        )
        .decode()
        .splitlines()
    )
    sizes = {
        Path(path).name: int(size)
        for path, size in (line.rsplit(" ", 1) for line in physical)
    }
    assert all(sizes.get(fid) == size for fid, size in metadata.items())
    summary["files_verified"] = len(metadata)
    summary["javascript_errors"] = len(errors)
    summary["server_error_responses"] = len(server_errors)
    (REPORT / "hasil.json").write_text(
        json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
