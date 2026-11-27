"""Add practice and activity to the original six courses without editing their records."""

import json
from datetime import datetime, timedelta

from operational_materials import PALETTES, material
from seed_operational import (
    Case,
    Course,
    Dataset,
    Person,
    commit_batch,
    existing_data,
    key,
    original_rows,
    slug,
    sql,
)

DATABASE = "edusphere"
MARKER = key("starter", "import")
CASES = [
    Case(
        "Teknologi",
        "Dasar Pengembangan Web Modern",
        "toko servis kecil ingin menerima permintaan janji temu lewat ponsel",
        "tujuh dari 19 pelanggan uji tidak menemukan tombol kirim pada layar sempit",
        "buat formulir HTML semantik, periksa fokus, dan uji pada dua lebar layar",
        "prototipe formulir janji temu dengan catatan pengujian",
    ),
    Case(
        "Desain",
        "UI/UX Design: Dari Ide ke Prototipe",
        "perpustakaan lingkungan menyederhanakan reservasi ruang belajar",
        "lima dari sembilan pengunjung menyangka ruang sudah dipesan sebelum konfirmasi",
        "gambarkan alur pemesanan dan uji arti tombol pada dua kondisi jadwal",
        "prototipe reservasi dan ringkasan temuan",
    ),
    Case(
        "Teknologi",
        "Analisis Data dengan Python",
        "usaha katering menggabungkan rekap pesanan dari dua dapur",
        "28 baris memakai bahasa tanggal berbeda dan 13 nomor pesanan muncul dua kali",
        "bakukan tanggal dan deduplikasi pesanan sebelum menghitung jumlah per dapur",
        "rekap pesanan bersih dan daftar baris yang perlu dikonfirmasi",
    ),
    Case(
        "Pengembangan Diri",
        "Komunikasi Efektif di Dunia Kerja",
        "tim kecil kebingungan saat perubahan jadwal dibagikan pada akhir shift",
        "tiga dari lima perubahan terakhir belum dikonfirmasi oleh petugas berikutnya",
        "susun pesan dengan waktu berlaku, tindakan yang diminta, dan konfirmasi penerimaan",
        "contoh pesan serah terima dan ukuran tindak lanjut",
    ),
    Case(
        "Bisnis",
        "Membangun Strategi Bisnis Digital",
        "usaha roti ingin memilih antara belanja iklan dan program pesan ulang",
        "74 dari 280 pelanggan membeli lagi pada bulan kedua, dan biaya iklan per pesanan naik 16%",
        "tetapkan batas biaya pilot dan bandingkan pesanan berulang dengan margin per kanal",
        "usulan pilot pemasaran empat pekan",
    ),
    Case(
        "Teknologi",
        "Java & Spring Boot untuk Pemula",
        "perusahaan peminjam alat membutuhkan satu sumber status inventaris",
        "12 dari 86 transaksi memiliki dua pengembalian dalam catatan",
        "pisahkan status transaksi dari stok dan validasi setiap pembaruan di lapisan layanan",
        "rancangan model data dan skenario validasi pengembalian",
    ),
]


def lookup(query):
    return json.loads(sql(query, DATABASE))


def starter_courses(owner):
    return (
        lookup(f"""
        SELECT json_agg(row_to_json(c)) FROM (
          SELECT c.id,c.title,c.created_at,c.status,c.sequential,c.min_score,c.price,
            (SELECT json_agg(l.id ORDER BY m.position,m.id,l.position,l.id)
             FROM modules m JOIN lessons l ON l.module_id=m.id
             WHERE m.course_id=c.id AND NOT m.archived AND NOT l.archived AND l.required) AS lessons,
            (SELECT json_agg(row_to_json(a)) FROM assessments a
             WHERE a.course_id=c.id AND NOT a.archived) AS assessments
          FROM courses c
          WHERE c.instructor_id='{owner.id}' AND c.thumbnail_id IS NULL
            AND NOT EXISTS (SELECT 1 FROM assignments a WHERE a.course_id=c.id)
            AND NOT EXISTS (SELECT 1 FROM prerequisites p WHERE p.course_id=c.id)
        ) c;
    """)
        or []
    )


def populate(dataset, cases, people, owner):
    dataset.courses = []
    for index, item in enumerate(CASES):
        raw = cases[item.title]
        (assessment,) = raw["assessments"]
        assert assessment["weight"] == 100 and assessment["required"]
        assert assessment["reveal"] == "IMMEDIATE" and assessment["opens_at"] is None
        assert assessment["closes_at"] is None and not assessment["randomize"]
        assert (
            not raw["sequential"] and raw["price"] == 0 and raw["status"] == "PUBLISHED"
        )
        created = datetime.fromisoformat(raw["created_at"])
        cid = raw["id"]
        aid = key("starter", "assignment", cid)
        evaluation = (
            assessment["id"],
            json.loads(assessment["questions"]),
            assessment["duration"],
            None,
            "IMMEDIATE",
        )
        course = Course(
            cid,
            item,
            owner,
            created,
            created,
            "PUBLISHED",
            0,
            False,
            raw["min_score"],
            None,
            0,
            "TEXT",
            [(lid, True) for lid in raw["lessons"]],
            [evaluation],
            aid,
        )
        dataset.courses.append(course)
        added = max(created + timedelta(hours=8), dataset.now - timedelta(days=12))
        attachment = dataset.file(
            course,
            owner,
            "starter-workbook",
            f"latihan-{slug(item.title)}.pdf",
            "application/pdf",
            material(item, PALETTES[index]),
            added,
        )
        dataset.add(
            "assignments",
            id=aid,
            course_id=cid,
            title=f"Latihan pilihan: {item.output}",
            instructions=f"Siapkan {item.output}. Mulai dari kondisi awal, jelaskan langkah yang dipilih, "
            "dan sebutkan apa yang akan diperiksa sebelum hasilnya dipakai oleh tim.",
            format="TEXT",
            required=False,
            weight=0,
            min_score=70,
            attachment_id=attachment,
        )
        members = []
        for person in dataset.rng.sample(people, [41, 32, 39, 29, 35, 33][index]):
            joined = max(added, person.created) + timedelta(
                hours=dataset.rng.randint(3, 128)
            )
            if joined + timedelta(days=2) >= dataset.now:
                continue
            eid = key("enrollment", cid, person.id)
            count = dataset.rng.choices([0, 1, 2, 3], [1, 2, 3, 7])[0]
            for i, (lid, required) in enumerate(course.lessons):
                dataset.add(
                    "enrollment_items",
                    enrollment_id=eid,
                    kind="LESSON",
                    item_id=lid,
                    required=required,
                )
                if i < count:
                    dataset.add(
                        "lesson_progress",
                        enrollment_id=eid,
                        lesson_id=lid,
                        completed_at=joined + timedelta(hours=2 + i * 4),
                    )
            dataset.add(
                "enrollment_items",
                enrollment_id=eid,
                kind="ASSESSMENT",
                item_id=assessment["id"],
                required=True,
            )
            dataset.add(
                "enrollment_items",
                enrollment_id=eid,
                kind="ASSIGNMENT",
                item_id=aid,
                required=False,
            )
            status = "ACTIVE"
            if count >= 2:
                outcome = "strong" if dataset.rng.random() < 0.76 else "fail"
                score = dataset.attempt(
                    course,
                    person,
                    "",
                    evaluation,
                    joined + timedelta(hours=16),
                    outcome,
                    1,
                )
                if score >= max(
                    raw["min_score"], assessment["min_score"]
                ) and count == len(course.lessons):
                    status = "COMPLETED"
                    dataset.certificate(
                        course, person, eid, joined + timedelta(hours=17), False
                    )
            if count >= 2 and dataset.rng.random() < 0.57:
                state = dataset.rng.choices(
                    ["GRADED", "SUBMITTED", "RETURNED"], [7, 4, 2]
                )[0]
                dataset.submission(
                    course,
                    person,
                    dataset.response(course),
                    joined + timedelta(hours=28),
                    state,
                    dataset.rng.random() < 0.18,
                )
            dataset.add(
                "enrollments",
                id=eid,
                user_id=person.id,
                course_id=cid,
                status=status,
                created_at=joined,
                last_lesson_id=course.lessons[count - 1][0] if count else None,
                passing_score=course.passing,
                sequential=False,
            )
            dataset.audit("ENROLLED", person.id, cid, joined, {"enrollment": eid})
            dataset.notice(
                person.id,
                f"Pendaftaran {item.title} berhasil.",
                "/learn/" + cid,
                joined,
            )
            members.append((person, joined))
        dataset.community(course, members)
    dataset.add(
        "audit_log",
        id=MARKER,
        actor_id=dataset.admin.id,
        action="STARTER_ACTIVITY_IMPORTED",
        object_id=None,
        detail={"synthetic": True, "courses": len(CASES)},
        created_at=dataset.now,
    )


CHECK = """
DO $check$
BEGIN
  IF (SELECT count(*) FROM operational_scope) <> 6 OR EXISTS (
    SELECT 1 FROM operational_scope sc WHERE NOT EXISTS (
      SELECT 1 FROM assignments a JOIN files f ON f.id=a.attachment_id AND f.course_id=a.course_id
      JOIN enrollment_items i ON i.kind='ASSIGNMENT' AND i.item_id=a.id
      JOIN enrollments e ON e.id=i.enrollment_id AND e.course_id=a.course_id
      WHERE a.course_id=sc.id AND NOT a.required AND NOT i.required AND a.weight=0
      GROUP BY a.id HAVING count(*) >= 20
    ) OR NOT EXISTS (SELECT 1 FROM threads t WHERE t.course_id=sc.id AND NOT t.hidden)
  ) THEN RAISE EXCEPTION 'Incomplete starter course activity'; END IF;
END
$check$;
"""


def main():
    check = f"SELECT count(*) FROM audit_log WHERE id='{MARKER}';"
    if sql(check, DATABASE).strip() == "1":
        print("Aktivitas kursus bawaan sudah tersedia.")
        return
    dataset = Dataset(existing_data(DATABASE), namespace=("starter",))
    owner = dataset.existing["demo"].get("INSTRUCTOR")
    if not owner:
        print("Kursus bawaan EduSphere tidak ditemukan.")
        return
    titles = {case.title for case in CASES}
    cases = {c["title"]: c for c in starter_courses(owner) if c["title"] in titles}
    if cases.keys() != titles:
        raise RuntimeError("Enam kursus bawaan tidak cocok dengan konfigurasi awal.")
    dataset.admin = dataset.editor = dataset.existing["demo"]["ADMIN"]
    people = [
        Person(row["id"], row["name"], datetime.fromisoformat(row["created_at"]))
        for row in lookup("""SELECT json_agg(row_to_json(u) ORDER BY u.id)
                  FROM (SELECT id,name,created_at FROM users WHERE role='STUDENT' AND status='ACTIVE'
                        AND email LIKE '%@akademi.edusphere.test') u;""")
    ]
    populate(dataset, cases, people, owner)
    previous = original_rows(DATABASE)
    commit_batch(dataset, DATABASE, check, CHECK)
    assert not previous - original_rows(DATABASE), (
        "Periksa perubahan baris sebelum/sesudah impor."
    )
    totals = {table: len(rows) for table, rows in dataset.rows.items() if rows}
    print(json.dumps(totals, sort_keys=True, indent=2))
    print(
        f"Seluruh {sum(previous.values())} baris sebelum impor tambahan tetap identik."
    )


if __name__ == "__main__":
    main()
