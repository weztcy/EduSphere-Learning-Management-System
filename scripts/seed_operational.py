"""Import mutually consistent synthetic learning histories into local PostgreSQL."""

import argparse
import json
import re
import subprocess
import tarfile
from collections import Counter, defaultdict
from dataclasses import dataclass
from datetime import UTC, datetime, timedelta
from io import BytesIO
from pathlib import Path
from random import Random
from secrets import token_urlsafe
from uuid import NAMESPACE_URL, uuid5

import bcrypt
from operational_materials import PALETTES, briefing_video, cover, material

ROOT = Path(__file__).resolve().parents[1]
ACCOUNT_FILE = ROOT / "data" / "operational-accounts.json"
DATASET = "edusphere-operational-v1"
ORIGIN = "http://localhost:5173"
DEMO_EMAILS = {
    "ADMIN": "admin@edusphere.local",
    "INSTRUCTOR": "pengajar@edusphere.local",
    "STUDENT": "peserta@edusphere.local",
}
FIRST_NAMES = [
    "Adelia",
    "Aditya",
    "Afifah",
    "Agung",
    "Ahmad",
    "Ajeng",
    "Alif",
    "Alya",
    "Ananda",
    "Andika",
    "Angga",
    "Anisa",
    "Ardi",
    "Arief",
    "Arini",
    "Arman",
    "Aulia",
    "Bagas",
    "Bayu",
    "Bima",
    "Citra",
    "Dewi",
    "Diah",
    "Dian",
    "Dinda",
    "Dina",
    "Dwi",
    "Ega",
    "Eka",
    "Erna",
    "Fajar",
    "Farah",
    "Farhan",
    "Fatimah",
    "Fauzan",
    "Fikri",
    "Fitri",
    "Galang",
    "Hana",
    "Hanif",
    "Hani",
    "Hendra",
    "Ika",
    "Ilham",
    "Indah",
    "Intan",
    "Iqbal",
    "Irfan",
    "Jihan",
    "Kevin",
    "Laras",
    "Lestari",
    "Lina",
    "Lukman",
    "Maulana",
    "Maya",
    "Melati",
    "Mira",
    "Nadia",
    "Nanda",
    "Naufal",
    "Nia",
    "Niken",
    "Nisa",
    "Novan",
    "Nur",
    "Putri",
    "Rahma",
    "Rahmat",
    "Raka",
    "Rani",
    "Ratih",
    "Rendra",
    "Reza",
    "Rian",
    "Rika",
    "Rina",
    "Rizki",
    "Rizky",
    "Sari",
    "Sekar",
    "Sinta",
    "Sofyan",
    "Suci",
    "Surya",
    "Taufik",
    "Tiara",
    "Umi",
    "Vina",
    "Wahyu",
    "Wulan",
    "Yogi",
    "Yolanda",
    "Yoga",
    "Yuni",
    "Zahra",
    "Zaki",
]
LAST_NAMES = [
    "Adinata",
    "Aditama",
    "Agustina",
    "Akbar",
    "Anggraini",
    "Anindita",
    "Ariyanto",
    "Ardana",
    "Ashari",
    "Atmadja",
    "Baskara",
    "Budiman",
    "Damayanti",
    "Darmawan",
    "Dhaniswara",
    "Fadillah",
    "Febriani",
    "Firmansyah",
    "Gunawan",
    "Hadi",
    "Halim",
    "Hamdani",
    "Handayani",
    "Hartanto",
    "Harjanto",
    "Hermawan",
    "Hidayat",
    "Ibrahim",
    "Iskandar",
    "Jatmiko",
    "Kurniawan",
    "Kusuma",
    "Laksono",
    "Latifah",
    "Maharani",
    "Mahendra",
    "Maheswari",
    "Maulana",
    "Mulyani",
    "Nugraha",
    "Nugroho",
    "Pamungkas",
    "Permana",
    "Pertiwi",
    "Pradana",
    "Pramesti",
    "Prasetya",
    "Pratama",
    "Pratiwi",
    "Purnama",
    "Putranto",
    "Rachman",
    "Ramadhani",
    "Riyadi",
    "Rosadi",
    "Ruslan",
    "Salsabila",
    "Santoso",
    "Saputra",
    "Sasmita",
    "Satrio",
    "Setiawan",
    "Setyaningrum",
    "Simanjuntak",
    "Subagyo",
    "Sukma",
    "Sundari",
    "Susanto",
    "Syahputra",
    "Utami",
    "Utomo",
    "Wardana",
    "Wibowo",
    "Widyasari",
    "Wijaya",
    "Wulandari",
    "Yuliani",
    "Yunita",
]
CITIES = [
    "Bandung",
    "Semarang",
    "Bekasi",
    "Surabaya",
    "Yogyakarta",
    "Makassar",
    "Malang",
    "Tangerang",
    "Bogor",
    "Depok",
    "Solo",
    "Denpasar",
    "Medan",
    "Palembang",
    "Balikpapan",
    "Cirebon",
    "Padang",
    "Banjarmasin",
    "Pontianak",
    "Sleman",
]
JOB_CONTEXTS = [
    (
        "menangani operasional gudang",
        "menelusuri selisih inventaris saat pergantian shift",
    ),
    ("membantu tim layanan pelanggan", "merapikan cara tim menindaklanjuti keluhan"),
    ("bekerja sebagai analis junior", "mempercepat penyiapan laporan bulanan"),
    ("mengelola toko daring keluarga", "mengatur katalog dan memantau pemesanan ulang"),
    ("mendampingi proyek internal", "memperjelas keputusan dan pemilik pekerjaan"),
    ("menangani administrasi cabang", "mengurangi pekerjaan koreksi berulang"),
    ("bekerja di tim produk", "menguji perubahan kecil sebelum rilis"),
    ("membantu pengelolaan keuangan usaha", "mengawasi biaya dan piutang"),
    ("mengurus jadwal tim ritel", "membagi beban kerja dengan lebih merata"),
    ("menjalankan usaha jasa", "membuat proses kerja yang mudah diteruskan ke rekan"),
    ("menyelesaikan magang operasi", "mencatat temuan lapangan dengan lebih rapi"),
    (
        "mengelola komunikasi merek",
        "menghubungkan kegiatan promosi dengan hasil penjualan",
    ),
]
INSTRUCTORS = [
    (
        "Maya Pertiwi",
        "Mendampingi staf gudang, analis, dan pemilik usaha dalam membangun laporan yang berangkat dari transaksi sehari-hari.",
    ),
    (
        "Arman Prasetya",
        "Mengembangkan layanan web dan membantu tim rilis menelusuri masalah dari log dan metrik.",
    ),
    (
        "Niken Maheswari",
        "Merancang layanan digital dari wawancara, peta proses, dan pengujian prototipe di perangkat pengguna.",
    ),
    (
        "Bagas Satrio",
        "Mendampingi usaha lokal menghitung biaya, menilai peluang pasar, dan menguji harga sebelum memperluas penjualan.",
    ),
    (
        "Diah Pramesti",
        "Memfasilitasi percakapan kinerja dan lokakarya menulis bagi supervisor operasional.",
    ),
    (
        "Rani Kurniawan",
        "Mengelola kampanye merek ritel dan menelaah perbedaan antara angka platform dengan pesanan yang benar-benar masuk.",
    ),
    (
        "Jatmiko Hadi",
        "Menangani perencanaan distribusi, pembelian, dan penyesuaian kapasitas gudang.",
    ),
    (
        "Sari Widyasari",
        "Bekerja dengan tim keuangan cabang pada rekonsiliasi, penutupan buku, dan penetapan tarif.",
    ),
    (
        "Ilham Wibowo",
        "Membantu tim SDM menyusun rubrik wawancara, jadwal rotasi, dan dukungan bagi supervisor baru.",
    ),
    (
        "Citra Anindita",
        "Mengembangkan panduan layanan pelanggan dan menata standar respons lintas kanal.",
    ),
    (
        "Rendra Adinata",
        "Mengelola proyek perubahan proses dari estimasi awal hingga penutupan dan retrospektif.",
    ),
    (
        "Fitri Handayani",
        "Mengelola otomasi formulir dan standar dokumen untuk tim yang bekerja dari beberapa kota.",
    ),
]


def key(*parts):
    return str(uuid5(NAMESPACE_URL, "/".join([DATASET, *map(str, parts)])))


def iso(instant):
    return instant.isoformat(timespec="seconds").replace("+00:00", "Z")


def slug(value):
    return re.sub(r"[^a-z0-9]+", "-", value.lower()).strip("-")


def run(*args, data=None):
    result = subprocess.run(
        ["docker", "compose", *args],
        cwd=ROOT,
        input=data,
        capture_output=True,
        check=False,
    )
    if result.returncode:
        raise RuntimeError(result.stderr.decode("utf-8", errors="replace").strip())
    return result.stdout


def sql(statement, database):
    return run(
        "exec",
        "-T",
        "db",
        "psql",
        "-XqAt",
        "-v",
        "ON_ERROR_STOP=1",
        "-U",
        "edusphere",
        "-d",
        database,
        data=statement.encode("utf-8"),
    ).decode("utf-8")


def copy_field(value):
    if value is None:
        return "\\N"
    if isinstance(value, (dict, list)):
        value = json.dumps(value, ensure_ascii=False, separators=(",", ":"))
    if isinstance(value, bool):
        return "t" if value else "f"
    if isinstance(value, datetime):
        return iso(value)
    return (
        str(value)
        .replace("\\", "\\\\")
        .replace("\t", "\\t")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
    )


@dataclass(frozen=True)
class Case:
    track: str
    title: str
    scene: str
    evidence: str
    action: str
    output: str


@dataclass(frozen=True)
class Person:
    id: str
    name: str
    created: datetime


@dataclass
class Course:
    id: str
    case: Case
    instructor: Person
    created: datetime
    published: datetime
    status: str
    price: int
    sequential: bool
    passing: int
    due: datetime | None
    penalty: int
    format: str
    lessons: list
    assessments: list
    assignment: str
    prerequisite: "Course | None" = None


class Dataset:
    def __init__(self, existing, namespace=()):
        self.now = datetime.now(UTC).replace(microsecond=0)
        self.rng = Random(32681196)
        self.existing = existing
        self.rows = defaultdict(list)
        self.assets = {}
        self.accounts = {}
        self.completions = {}
        self.thumbnails = []
        self.account_access = {}
        self.namespace = namespace

    def add(self, table, **row):
        self.rows[table].append(row)

    def audit(self, event, actor, subject, at, detail):
        self.add(
            "audit_log",
            id=key(*self.namespace, "audit", event, len(self.rows["audit_log"])),
            actor_id=actor,
            action=event,
            object_id=subject,
            detail=detail,
            created_at=at,
        )

    def notice(self, user, message, link, at):
        read = self.rng.random() < (0.82 if self.now - at > timedelta(days=8) else 0.43)
        self.add(
            "notifications",
            id=key(*self.namespace, "notice", user, len(self.rows["notifications"])),
            user_id=user,
            message=message,
            link=link,
            created_at=at,
            is_read=read,
        )

    def file(self, course, owner, tag, name, mime, contents, created):
        fid = key("file", course.id, owner.id, tag)
        assert fid not in self.assets
        self.assets[fid] = contents
        self.add(
            "files",
            id=fid,
            owner_id=owner.id,
            course_id=course.id,
            name=name,
            mime=mime,
            size=len(contents),
            extension=name.rsplit(".", 1)[1],
            created_at=created,
        )
        return fid

    def person(
        self, name, label, role, bio, status="ACTIVE", showcase=False, verified=True
    ):
        uid = key("user", label)
        email = slug(name).replace("-", ".") + "@akademi.edusphere.test"
        if showcase:
            secret = token_urlsafe(24)
            password = bcrypt.hashpw(
                secret.encode(), bcrypt.gensalt(rounds=12)
            ).decode()
            self.accounts[role] = {"email": email, "password": secret, "id": uid}
        else:
            password = self.discarded_hash
        created = self.now - timedelta(
            days=self.rng.randrange(25, 310), hours=self.rng.randrange(16)
        )
        if role != "STUDENT":
            created = self.now - timedelta(days=self.rng.randrange(325, 480))
        last = self.now - timedelta(
            days=self.rng.randrange(0, 12), hours=self.rng.randrange(18)
        )
        if status != "ACTIVE":
            last = max(created, self.now - timedelta(days=self.rng.randrange(13, 61)))
        self.add(
            "users",
            id=uid,
            name=name,
            email=email,
            password=password,
            role=role,
            status=status,
            bio=bio,
            verified=verified,
            created_at=created,
            last_active=last if verified else None,
        )
        self.account_access[uid] = (status, last)
        return Person(uid, name, created)

    def people(self):
        self.discarded_hash = bcrypt.hashpw(
            token_urlsafe(40).encode(), bcrypt.gensalt(rounds=12)
        ).decode()
        self.admin = self.person(
            "Hana Kusumawardani",
            "admin",
            "ADMIN",
            "Mengelola kalender program, review materi, dan tindak lanjut laporan peserta.",
            showcase=True,
        )
        self.editor = self.person(
            "Damar Aditama",
            "admin-editor",
            "ADMIN",
            "Menelaah kurikulum keterampilan kerja dan membantu menjaga standar penilaian.",
        )
        self.instructors = [
            self.person(name, f"instructor-{i}", "INSTRUCTOR", bio, showcase=i == 0)
            for i, (name, bio) in enumerate(INSTRUCTORS)
        ]
        self.student = self.person(
            "Nisa Rahayu",
            "student",
            "STUDENT",
            "Analis operasional di Semarang. Sedang memperbaiki alur pelaporan stok dan retur.",
            showcase=True,
        )
        self.students = [self.student]
        names = self.rng.sample(
            [(first, last) for first in FIRST_NAMES for last in LAST_NAMES], 624
        )
        for i, (first, last) in enumerate(names):
            city = self.rng.choice(CITIES)
            job, focus = self.rng.choice(JOB_CONTEXTS)
            bio = self.rng.choice(
                [
                    f"Saya {job} di {city}. Saat ini ingin {focus}.",
                    f"Berdomisili di {city}, sehari-hari {job}. Sedang belajar untuk {focus}.",
                    f"Berbasis di {city}. Saya {job} dan sedang mencari cara untuk {focus}.",
                    f"Kegiatan utama saya {job}. Di tim {city}, saya ingin {focus}.",
                ]
            )
            status = ("BLOCKED" if i < 9 else "INACTIVE") if i < 31 else "ACTIVE"
            person = self.person(
                f"{first} {last}",
                f"student-{i}",
                "STUDENT",
                bio,
                status,
                verified=i % 41 != 0,
            )
            self.students.append(person)
            if i % 8 == 0:
                self.audit(
                    "USER_CREATED",
                    self.admin.id,
                    person.id,
                    person.created,
                    {
                        "email": slug(person.name).replace("-", ".")
                        + "@akademi.edusphere.test"
                    },
                )
            if status != "ACTIVE":
                self.audit(
                    "USER_CHANGED",
                    self.admin.id,
                    person.id,
                    self.now - timedelta(days=2 + i % 12),
                    {
                        "status": status,
                        "reason": "Akun ditutup atas permintaan peserta."
                        if status == "INACTIVE"
                        else "Akun dibatasi setelah verifikasi keanggotaan.",
                    },
                )

    def questions(self, course, aid, exam, index):
        c = course.case
        rows = [
            (
                "SINGLE",
                f"Catatan awal menunjukkan bahwa {c.evidence}. Langkah pertama mana yang paling kuat dasarnya?",
                [
                    c.action.capitalize(),
                    "Terapkan perubahan seragam sebelum memeriksa sumber catatan.",
                    "Tetapkan target baru berdasarkan hasil terbaik satu hari.",
                    "Lewati data awal dan mulai dari pendapat tim.",
                ],
                [0],
                "Langkah yang bisa ditelusuri ke data awal lebih mudah diuji dan dipertanggungjawabkan.",
            ),
            (
                "MULTIPLE",
                f"Apa yang perlu dicatat sebelum menyerahkan {c.output}? Pilih dua.",
                [
                    "Sumber dan rentang waktu bukti yang dipakai.",
                    "Asumsi yang dapat mengubah rekomendasi.",
                    "Nama alat yang dipakai tanpa penjelasan cara kerja.",
                    "Satu hasil terbaik tanpa pembanding.",
                ],
                [0, 1],
                "Sumber dan asumsi membantu penelaah mengulang pemeriksaan serta memahami batasnya.",
            ),
            (
                "BOOLEAN",
                f"Dalam kasus ini, perubahan bisa dinilai dari satu observasi setelah tim mulai {c.action}.",
                ["Benar", "Salah"],
                [1],
                "Bandingkan beberapa pengamatan dengan kondisi awal sebelum menilai dampak.",
            ),
            (
                "SINGLE",
                f"Tim mencoba membuat {c.output}. Catatan mana yang paling memudahkan serah terima?",
                [
                    "Ukuran awal, hasil terbaru, keputusan, dan pemilik tindak lanjut.",
                    "Kumpulan tangkapan layar tanpa tanggal.",
                    "Daftar rapat dan nama peserta saja.",
                    "Rangkuman keputusan tanpa ukuran yang dipakai.",
                ],
                [0],
                "Penerima perlu mengetahui keputusan, dasar bukti, dan siapa yang akan menindaklanjuti.",
            ),
            (
                "SHORT" if exam and index % 4 != 3 else "SINGLE",
                f"Usulkan keputusan untuk kasus ini. Jelaskan bagaimana {c.evidence} memengaruhi pilihan Anda."
                if exam and index % 4 != 3
                else f"Kapan {c.output} layak diuji oleh tim yang lebih luas?",
                []
                if exam and index % 4 != 3
                else [
                    "Saat sumber, batas pengujian, dan ukuran hasil sudah jelas.",
                    "Saat tampilan dokumen selesai walau data belum ditinjau.",
                    "Setelah semua asumsi dihapus dari catatan.",
                ],
                [] if exam and index % 4 != 3 else [0],
                "Nilai kualitas alasan, keterhubungan dengan data, dan kelayakan pemeriksaan berikutnya.",
            ),
        ]
        questions = [
            {
                "id": key("question", aid, i),
                "type": kind,
                "text": stem,
                "options": options,
                "correct": correct,
                "explanation": explanation,
                "weight": 40
                if exam and kind == "SHORT"
                else 15
                if exam and index % 4 != 3
                else 20,
            }
            for i, (kind, stem, options, correct, explanation) in enumerate(rows)
        ]
        return self.shuffled_questions(questions)

    def shuffled_questions(self, questions):
        result = []
        for question in questions:
            q = question.copy()
            if q["type"] in ("SINGLE", "MULTIPLE"):
                order = self.rng.sample(range(len(q["options"])), len(q["options"]))
                q["options"] = [q["options"][i] for i in order]
                q["correct"] = [
                    new for new, old in enumerate(order) if old in q["correct"]
                ]
            result.append(q)
        self.rng.shuffle(result)
        return result

    def catalog(self):
        with (ROOT / "scripts" / "operational_curriculum.txt").open(
            encoding="utf-8"
        ) as source:
            cases = [
                Case(*line.strip().split("|"))
                for line in source
                if line.strip() and not line.startswith("#")
            ]
        by_track = defaultdict(list)
        demo = self.existing["demo"]
        for case in cases:
            by_track[case.track].append(case)
        self.courses = []
        latest = [key("course", group[0].title) for group in by_track.values()]
        for track_index, (track, group) in enumerate(by_track.items()):
            category_id = self.existing["categories"].get(track, key("category", track))
            if track not in self.existing["categories"]:
                self.add("categories", id=category_id, name=track, archived=False)
                self.audit(
                    "CATEGORY_CREATED",
                    self.editor.id,
                    category_id,
                    self.now - timedelta(days=285),
                    {"name": track},
                )
            for i, case in enumerate(group):
                cid = key("course", case.title)
                owner = self.instructors[track_index]
                if i == 0 or (i == 2 and track_index < 10):
                    owner = self.instructors[0]
                demo_instructor = demo.get("INSTRUCTOR")
                if (
                    i == 1
                    and demo_instructor
                    and self.now - demo_instructor.created > timedelta(days=12)
                ):
                    owner = demo_instructor
                status, price = "PUBLISHED", 0
                if i == 4:
                    status = [
                        "PENDING_REVIEW",
                        "DRAFT",
                        "PUBLISHED",
                        "REJECTED",
                        "ARCHIVED",
                        "PUBLISHED",
                        "PENDING_REVIEW",
                        "DRAFT",
                        "PUBLISHED",
                        "REJECTED",
                        "ARCHIVED",
                        "PENDING_REVIEW",
                    ][track_index]
                    if status == "PUBLISHED":
                        price = [149000, 189000, 229000][track_index % 3]
                if i == 5:
                    status = "PUBLISHED"
                age = self.rng.randrange(80, 246)
                if i == 3:
                    age = self.rng.randrange(13, 60)
                if i == 4 and status in {"DRAFT", "PENDING_REVIEW", "REJECTED"}:
                    age = self.rng.randrange(3, 12)
                created = self.now - timedelta(days=age, hours=self.rng.randrange(15))
                created = max(created, owner.created + timedelta(seconds=1))
                publish = created + timedelta(days=2)
                due = None
                if i == 1:
                    due = self.now + timedelta(hours=19 + track_index * 13)
                elif i == 2 or i == 5:
                    due = self.now - timedelta(days=16 + track_index * 2)
                elif i == 3:
                    due = self.now + timedelta(days=22 + track_index)
                penalty = [0, 5, 8, 10][(i + track_index) % 4]
                form = "BOTH" if i in (0, 2) else "FILE" if i == 3 else "TEXT"
                course = Course(
                    cid,
                    case,
                    owner,
                    created,
                    publish,
                    status,
                    price,
                    i % 2 == 1,
                    72 if i in (2, 5) else 70,
                    due,
                    penalty,
                    form,
                    [],
                    [],
                    key("assignment", cid),
                )
                if status == "PUBLISHED" and not price and i == 5:
                    course.prerequisite = self.courses[-5]
                    course.created = max(
                        course.created,
                        course.prerequisite.published + timedelta(days=10),
                    )
                    course.published = course.created + timedelta(days=2)
                self.course_material(course, category_id, track_index, i, latest)
                self.courses.append(course)
        self.add(
            "categories",
            id=key("category", "Lokakarya Mitra 2025"),
            name="Lokakarya Mitra 2025",
            archived=True,
        )
        self.audit(
            "CATEGORY_UPDATED",
            self.editor.id,
            key("category", "Lokakarya Mitra 2025"),
            self.now - timedelta(days=91),
            {"archived": True, "reason": "Program mitra berakhir."},
        )

    def course_material(self, course, category, track_index, index, first_ids):
        c, owner, cid = course.case, course.instructor, course.id
        palette = PALETTES[track_index]
        name = slug(c.title)
        preview = self.file(
            course,
            owner,
            "cover",
            f"{name}.jpg",
            "image/jpeg",
            cover(c, palette, index + track_index * 2),
            course.created,
        )
        workbook = self.file(
            course,
            owner,
            "workbook",
            f"lembar-kerja-{name}.pdf",
            "application/pdf",
            material(c, palette),
            course.created,
        )
        slides = self.file(
            course,
            owner,
            "slides",
            f"ringkasan-{name}.pdf",
            "application/pdf",
            material(c, palette, slides=True),
            course.created,
        )
        video = None
        if index == 0:
            video = self.file(
                course,
                owner,
                "video",
                f"briefing-{name}.mp4",
                "video/mp4",
                briefing_video(c, palette),
                course.created,
            )
        note = {
            "PUBLISHED": "Silabus ditinjau. Konteks kasus, bukti, dan rubrik sudah selaras.",
            "REJECTED": "Jelaskan cara penelaah menilai alternatif peserta dan tambahkan contoh bukti yang bisa diuji.",
            "ARCHIVED": "Angkatan terakhir selesai. Riwayat belajar tetap tersedia bagi peserta terdaftar.",
        }.get(course.status, "")
        updated = course.published
        if course.status == "ARCHIVED":
            updated = self.now - timedelta(days=3)
        self.add(
            "courses",
            id=cid,
            instructor_id=owner.id,
            category_id=category,
            title=c.title,
            summary=f"Studi kasus: {c.scene}. Latihan berakhir dengan {c.output}.",
            description=f"Berangkat dari kasus ketika {c.scene}. Catatan awal menunjukkan bahwa {c.evidence}.\n\n"
            f"Di kelas ini, Anda akan {c.action}. Pengajar membahas asumsi yang perlu dicek sebelum "
            f"rekomendasi diterapkan. Hasil akhirnya berupa {c.output}.",
            objectives=f"Menjelaskan dampak dari kondisi awal: {c.evidence}.\n"
            f"Mencoba langkah kerja: {c.action}.\nMenyerahkan {c.output} dengan dasar keputusan yang dapat diperiksa.",
            level=["Pemula", "Menengah", "Menengah", "Pemula", "Lanjutan", "Lanjutan"][
                index
            ],
            language="Bahasa Indonesia",
            duration=95 + 15 * index + 5 * (track_index % 4),
            price=course.price,
            status=course.status,
            min_score=course.passing,
            sequential=course.sequential,
            review_note=note,
            thumbnail_id=None,
            created_at=course.created,
            updated_at=updated,
        )
        self.thumbnails.append((cid, preview))
        self.audit("COURSE_CREATED", owner.id, cid, course.created, {"title": c.title})
        if course.status != "DRAFT":
            self.audit(
                "COURSE_STATUS",
                owner.id,
                cid,
                course.created + timedelta(days=1),
                {"status": "PENDING_REVIEW", "note": ""},
            )
        if course.status in ("PUBLISHED", "ARCHIVED", "REJECTED"):
            status = "PUBLISHED" if course.status == "ARCHIVED" else course.status
            self.audit(
                "COURSE_STATUS",
                self.editor.id,
                cid,
                course.published,
                {"status": status, "note": note},
            )
            self.notice(
                owner.id,
                f"{c.title}: "
                + (
                    "kursus terbit." if status == "PUBLISHED" else "ada catatan revisi."
                ),
                "/manage/" + cid,
                course.published,
            )
        if course.status == "ARCHIVED":
            self.audit(
                "COURSE_STATUS",
                self.editor.id,
                cid,
                updated,
                {"status": "ARCHIVED", "note": note},
            )
        if course.prerequisite:
            self.add(
                "prerequisites",
                course_id=cid,
                required_course_id=course.prerequisite.id,
            )
        modules = [
            (
                "Membaca situasi dan data awal",
                [
                    (
                        "Kasus dan batas keputusan",
                        "TEXT",
                        None,
                        "",
                        (
                            f"Bayangkan Anda bergabung dengan tim yang sedang menghadapi situasi ini: {c.scene}. "
                            f"Bukti yang tersedia: {c.evidence}.\n\nTuliskan siapa yang terdampak dan satu keputusan yang harus diambil pekan ini. "
                            "Tandai informasi yang masih perlu dikonfirmasi sebelum merekomendasikan tindakan."
                        ),
                    ),
                    (
                        "Lembar kerja penelaahan",
                        "DOCUMENT",
                        workbook,
                        "",
                        f"Buka lembar kerja dan salin informasi yang dapat diverifikasi. Gunakan situasi awal untuk menyiapkan {c.output}.",
                    ),
                    (
                        "Briefing kasus" if video else "Asumsi yang perlu diuji",
                        "VIDEO" if video else "TEXT",
                        video,
                        "",
                        (
                            f"Perhatikan bagaimana tim beralih dari bukti awal menuju tindakan: {c.action}. "
                            "Tentukan kondisi yang akan membuat Anda mengubah pilihan awal."
                        ),
                    ),
                ],
            ),
            (
                "Menyiapkan rekomendasi dan uji coba",
                [
                    (
                        "Ringkasan langkah kerja",
                        "PRESENTATION",
                        slides,
                        "",
                        f"Bahan tayang merangkum kasus, bukti, dan keputusan. Gunakan sebelum membagikan {c.output}.",
                    ),
                    (
                        "Uji skenario pembanding",
                        "TEXT",
                        None,
                        "",
                        (
                            f"Anda diusulkan untuk {c.action}. Buat satu skenario yang mempertahankan proses lama dan satu versi uji kecil.\n\n"
                            f"Bandingkan keduanya dengan kondisi awal ({c.evidence}). Cantumkan batas waktu uji, pemilik, dan ukuran hasil."
                        ),
                    ),
                    (
                        "Rujukan lintas topik",
                        "LINK",
                        None,
                        ORIGIN
                        + "/courses/"
                        + first_ids[(track_index + 1) % len(first_ids)],
                        "Lihat cara bidang lain menjelaskan kondisi awal dan hasil kerja. Bawa satu teknik penelaahan yang dapat diterapkan pada kasus ini.",
                    ),
                ],
            ),
        ]
        for m, (heading, lessons) in enumerate(modules):
            mid = key("module", cid, m)
            self.add("modules", id=mid, course_id=cid, title=heading, position=m)
            for i, (title, kind, fid, url, content) in enumerate(lessons):
                lid = key("lesson", mid, i)
                required = kind != "LINK"
                duration = {
                    "LINK": 5,
                    "VIDEO": 4,
                    "DOCUMENT": 12,
                    "PRESENTATION": 11,
                    "TEXT": 14,
                }[kind]
                self.add(
                    "lessons",
                    id=lid,
                    module_id=mid,
                    title=title,
                    kind=kind,
                    file_id=fid,
                    url=url,
                    content=content,
                    required=required,
                    downloadable=kind != "VIDEO",
                    position=i,
                    duration=duration,
                )
                course.lessons.append((lid, required))
        self.evaluations(course, workbook, index)

    def evaluations(self, course, workbook, index):
        for exam in (False, True):
            aid = key("assessment", course.id, exam)
            qs = self.questions(course, aid, exam, index)
            duration = 35 if exam else 15
            opens = course.published
            closes = self.now + timedelta(days=45) if exam and index == 3 else None
            if closes and course.status not in ("PUBLISHED", "ARCHIVED"):
                closes = None
            reveal = "AFTER_END" if exam and closes else "IMMEDIATE"
            title = (
                "Ujian penerapan dan keputusan" if exam else "Kuis membaca bukti kasus"
            )
            self.add(
                "assessments",
                id=aid,
                course_id=course.id,
                title=title,
                kind="EXAM" if exam else "QUIZ",
                instructions=(
                    "Gunakan bukti dalam studi kasus. Jika ada jawaban singkat, jelaskan alasan Anda."
                    if exam
                    else "Tinjau situasi awal, asumsi, dan langkah uji sebelum menjawab."
                ),
                duration=duration,
                max_attempts=2 if exam else 3,
                min_score=70,
                required=True,
                weight=35 if exam else 25,
                opens_at=opens,
                closes_at=closes,
                randomize=exam,
                reveal=reveal,
                questions=qs,
            )
            course.assessments.append((aid, qs, duration, closes, reveal))
            self.audit(
                "ASSESSMENT_CREATED",
                course.instructor.id,
                aid,
                course.created,
                {"course_id": course.id},
            )
        deliver = {
            "FILE": "Lampirkan hasil sebagai PDF atau TXT.",
            "BOTH": "Isi ringkasan keputusan dan lampirkan PDF atau TXT.",
            "TEXT": "Tulis jawaban langsung pada formulir pengumpulan.",
        }[course.format]
        self.add(
            "assignments",
            id=course.assignment,
            course_id=course.id,
            title="Proyek praktik: " + course.case.output,
            instructions=f"Siapkan {course.case.output}. Jelaskan kondisi awal, satu alternatif, dan ukuran tindak lanjut. "
            f"Rubrik menilai penggunaan bukti (35), ketepatan langkah (40), dan kejelasan kesimpulan (25). {deliver}",
            due_at=course.due,
            allow_late=course.due is not None and index != 3,
            penalty=course.penalty,
            format=course.format,
            required=True,
            weight=40,
            min_score=70,
            max_size=10485760,
            extensions="pdf,txt",
            attachment_id=workbook,
        )

    def attempt(self, course, person, activity, assessment, start, outcome, number):
        aid, original, duration, closes, _ = assessment
        tid = key("attempt", aid, person.id, number)
        questions = (
            self.shuffled_questions(original)
            if len(course.assessments) > 1 and assessment == course.assessments[1]
            else original
        )
        objective = [q for q in questions if q["type"] != "SHORT"]
        errors = {
            "strong": self.rng.choices([0, 1], [2, 3])[0],
            "fail": self.rng.randint(2, 3),
            "manual": self.rng.choice([0, 1]),
        }[outcome]
        if outcome == "strong" and len(objective) < len(questions):
            errors = 0 if self.rng.random() < 0.57 else 1
        if outcome == "strong" and len(objective) < 3:
            errors = 0
        missed = {
            q["id"] for q in self.rng.sample(objective, min(errors, len(objective)))
        }
        answers, points = {}, 0
        total = sum(q["weight"] for q in questions)
        for question in questions:
            qid = question["id"]
            if question["type"] == "SHORT":
                answers[qid] = activity
                if outcome != "manual":
                    fraction = (
                        self.rng.uniform(0.72, 0.98)
                        if outcome == "strong"
                        else self.rng.uniform(0.25, 0.59)
                    )
                    points += round(question["weight"] * fraction)
                continue
            if qid in missed:
                answers[qid] = [
                    next(
                        i
                        for i in range(len(question["options"]))
                        if i not in question["correct"]
                    )
                ]
            else:
                points += question["weight"]
                answers[qid] = question["correct"]
        expires = (
            min(start + timedelta(minutes=duration), closes)
            if closes
            else start + timedelta(minutes=duration)
        )
        submitted = min(
            start + timedelta(minutes=self.rng.randrange(5, duration)), expires
        )
        score = None if outcome == "manual" else round(points * 100 / total)
        feedback = ""
        if score is not None and len(objective) != len(questions):
            feedback = self.rng.choice(
                [
                    "Alasan mengikuti catatan awal. Tambahkan batas waktu dan ukuran untuk meninjau keputusan.",
                    "Pilihan Anda bisa diuji. Sebutkan penanggung jawab saat hasil uji berbeda dari perkiraan.",
                    "Hubungkan satu angka dari kasus dengan keputusan yang akan Anda ambil di pekan pertama.",
                    "Pertimbangkan skenario pembanding dan jelaskan data yang dapat membatalkan kesimpulan.",
                ]
            )
            self.audit(
                "ATTEMPT_GRADE",
                course.instructor.id,
                tid,
                submitted + timedelta(hours=2),
                {
                    "previous": "ungraded",
                    "score": score,
                    "reason": "Jawaban singkat diperiksa sesuai rubrik.",
                },
            )
        self.add(
            "attempts",
            id=tid,
            assessment_id=aid,
            user_id=person.id,
            number=number,
            started_at=start,
            expires_at=expires,
            submitted_at=submitted,
            status="NEEDS_REVIEW" if score is None else "SUBMITTED",
            snapshot=questions,
            answers=answers,
            score=score,
            feedback=feedback,
        )
        return score

    def response(self, course):
        c = course.case
        place = self.rng.choice(
            [
                "cabang utama",
                "tim akhir pekan",
                "satu kelompok kerja",
                "lokasi dengan volume paling stabil",
                "tim yang mencatat kasus awal",
            ]
        )
        period = self.rng.choice(
            [
                "lima hari kerja",
                "dua pekan",
                "satu siklus kerja",
                "tiga kali pengamatan",
            ]
        )
        return self.rng.choice(
            [
                (
                    f"Saya mulai dari {place}. Mengingat {c.evidence}, saya akan {c.action}. "
                    f"Saya membandingkan hasil selama {period} dengan catatan awal dan mencatat pengecualian."
                ),
                (
                    f"Saya mengusulkan {c.output}. Uji pertama saya batasi pada {place} selama {period}. "
                    f"Langkah yang saya pilih adalah {c.action}. Perubahan baru diperluas setelah hasilnya bisa diulang."
                ),
                (
                    f"Untuk {place}, kondisi awalnya {c.evidence}. Saya ingin memeriksa hasil selama {period} "
                    f"dan melihat apakah langkah untuk {c.action} bisa direplikasi di kelompok lain."
                ),
                (
                    f"Ukuran awal saya ambil dari temuan bahwa {c.evidence}. "
                    f"Saya akan mengumpulkan {c.output} dengan data dari {place}. Setelah {period}, hasilnya dibahas bersama pemilik proses."
                ),
            ]
        )

    def submission(self, course, person, response, submitted, state, revised):
        cid, aid = course.id, course.assignment
        sid = key("submission", aid, person.id)
        if state == "LATE":
            assert course.due and submitted > course.due
        late = bool(course.due and submitted > course.due)
        file_id = None
        content = "" if course.format == "FILE" else response
        if course.format != "TEXT":
            body = f"{course.case.title}\n{person.name}\n\n{response}\n\nHasil kerja: {course.case.output}.\n"
            file_id = self.file(
                course,
                person,
                "project",
                f"proyek-{slug(person.name)}.txt",
                "text/plain",
                body.encode(),
                submitted,
            )
        feedback = ""
        graded = state in ("GRADED", "RETURNED")
        raw = self.rng.randint(83, 98) if state == "GRADED" else None
        score = raw - (course.penalty if late else 0) if raw is not None else None
        if graded:
            feedback = (
                self.rng.choice(
                    [
                        "Angka awal sudah punya rujukan. Tambahkan siapa yang mencatat hasil jika uji dilanjutkan.",
                        "Pertahankan pembanding pada kondisi yang sama, terutama jika volume harian berubah.",
                        "Rangkuman mudah dipahami. Sertakan satu contoh data yang sengaja dikeluarkan dari perhitungan.",
                        "Hubungan bukti dengan usulan cukup jelas. Pertajam batas waktu sebelum keputusan berikutnya.",
                    ]
                )
                if state == "GRADED"
                else self.rng.choice(
                    [
                        "Mohon tambahkan dasar perbandingan dan pihak yang akan menerima hasil uji.",
                        "Sertakan angka awal kasus dan tunjukkan bagaimana angka itu mengubah rekomendasi Anda.",
                        "Perjelas satu kriteria yang menyatakan percobaan berhasil. Setelah itu kirimkan revisinya.",
                    ]
                )
            )
        self.add(
            "submissions",
            id=sid,
            assignment_id=aid,
            user_id=person.id,
            content=content,
            file_id=file_id,
            submitted_at=submitted,
            status=state,
            late=late,
            score=score,
            feedback=feedback,
            graded_by=course.instructor.id if graded else None,
            published=state == "GRADED",
        )
        if revised:
            previous_time = submitted - timedelta(hours=7)
            previous_response = f"Catatan awal: {course.case.evidence}. Rincian skenario pembanding masih saya periksa."
            previous_file = None
            if course.format != "TEXT":
                previous_file = self.file(
                    course,
                    person,
                    "project-original",
                    f"catatan-awal-{slug(person.name)}.txt",
                    "text/plain",
                    previous_response.encode(),
                    previous_time,
                )
            snapshot = {
                "id": sid,
                "assignment_id": aid,
                "user_id": person.id,
                "content": previous_response if course.format != "FILE" else "",
                "file_id": previous_file,
                "submitted_at": iso(previous_time),
                "status": "RETURNED",
                "late": bool(course.due and previous_time > course.due),
                "score": None,
                "feedback": "Masukkan skenario pembanding dan ukuran hasil awal.",
                "graded_by": course.instructor.id,
                "published": False,
            }
            self.add(
                "submission_versions",
                id=key("version", sid),
                submission_id=sid,
                snapshot=snapshot,
                created_at=submitted,
            )
            self.audit(
                "SUBMISSION_GRADE",
                course.instructor.id,
                sid,
                previous_time + timedelta(hours=2),
                {
                    "previous": "ungraded",
                    "raw_score": 0,
                    "score": 0,
                    "reason": snapshot["feedback"],
                },
            )
        if self.rng.random() < 0.37:
            self.notice(
                course.instructor.id,
                f"{person.name} mengirim proyek untuk {course.case.title}.",
                "/manage/" + cid,
                submitted,
            )
        if graded:
            graded_at = submitted + timedelta(hours=4)
            self.audit(
                "SUBMISSION_GRADE",
                course.instructor.id,
                sid,
                graded_at,
                {
                    "previous": "ungraded",
                    "raw_score": raw or 0,
                    "score": score or 0,
                    "reason": "Pemeriksaan berdasarkan rubrik tugas."
                    if score is not None
                    else feedback,
                },
            )
            self.notice(
                person.id,
                f"Nilai proyek {course.case.title} tersedia."
                if score is not None
                else f"Pengajar meminta revisi proyek {course.case.title}.",
                "/learn/" + cid,
                graded_at,
            )
        return score

    def certificate(self, course, person, eid, issued, revoked):
        cert = key("certificate", eid)
        code = "EDU-" + cert.replace("-", "")[:16].upper()
        reason = (
            "Penerbitan atas nama peserta ganda dibatalkan setelah verifikasi identitas."
            if revoked
            else ""
        )
        self.add(
            "certificates",
            id=cert,
            enrollment_id=eid,
            code=code,
            student_name=person.name,
            course_title=course.case.title,
            instructor_name=course.instructor.name,
            issued_at=issued,
            status="REVOKED" if revoked else "VALID",
            reason=reason,
        )
        self.audit("CERTIFICATE_ISSUED", None, eid, issued, {"code": code})
        self.notice(
            person.id,
            f"Sertifikat {course.case.title} sudah tersedia.",
            "/certificates",
            issued,
        )
        if revoked:
            self.audit(
                "CERTIFICATE_REVOKED",
                self.admin.id,
                cert,
                issued + timedelta(hours=8),
                {"reason": reason},
            )

    def enrollment(self, course, person, at, end, path):
        cid, uid = course.id, person.id
        eid = key("enrollment", cid, uid)
        # Shorter histories are spread out over hours, while older members have gaps between visits.
        hours = (end - at).total_seconds() / 3600
        finish = at + timedelta(
            hours=min(self.rng.uniform(0.67, 0.94) * hours, self.rng.uniform(235, 820))
        )
        span = finish - at
        status = path if path in ("SUSPENDED", "CANCELLED") else "ACTIVE"
        lesson_count = {
            "graduate": 6 if self.rng.random() < 0.65 else 5,
            "submitted": 5,
            "returned": 5,
            "review": 5,
            "late": 5,
            "failed": 5,
            "working": self.rng.randrange(1, 5),
            "new": 0,
            "CANCELLED": self.rng.randrange(0, 3),
            "SUSPENDED": self.rng.randrange(0, 4),
        }[path]
        self.notice(
            uid, f"Pendaftaran {course.case.title} berhasil.", "/learn/" + cid, at
        )
        self.audit("ENROLLED", uid, cid, at, {"enrollment": eid})
        for order, (lid, required) in enumerate(course.lessons, 1):
            self.add(
                "enrollment_items",
                enrollment_id=eid,
                kind="LESSON",
                item_id=lid,
                required=required,
            )
            if order <= lesson_count:
                self.add(
                    "lesson_progress",
                    enrollment_id=eid,
                    lesson_id=lid,
                    completed_at=at + span * (0.09 + order * 0.079),
                )
        quiz_at, exam_at = at + span * 0.56, at + span * 0.73
        answers = self.response(course)
        if (
            path in ("graduate", "submitted", "returned", "review", "late", "failed")
            or lesson_count >= 3
        ):
            retry = path != "failed" and self.rng.random() < 0.24
            first_quiz = self.attempt(
                course,
                person,
                answers,
                course.assessments[0],
                quiz_at,
                "fail" if retry or path == "failed" else "strong",
                1,
            )
            quiz_score = (
                self.attempt(
                    course,
                    person,
                    answers,
                    course.assessments[0],
                    quiz_at + span * 0.09,
                    "strong",
                    2,
                )
                if retry
                else first_quiz
            )
        else:
            quiz_score = None
        for aid, *_ in course.assessments:
            self.add(
                "enrollment_items",
                enrollment_id=eid,
                kind="ASSESSMENT",
                item_id=aid,
                required=True,
            )
        exam_score = None
        if path in ("graduate", "submitted", "returned", "review", "late", "failed"):
            has_short = any(q["type"] == "SHORT" for q in course.assessments[1][1])
            exam_score = self.attempt(
                course,
                person,
                answers,
                course.assessments[1],
                exam_at,
                "manual"
                if path == "review" and has_short
                else "fail"
                if path == "failed"
                else "strong",
                1,
            )
        self.add(
            "enrollment_items",
            enrollment_id=eid,
            kind="ASSIGNMENT",
            item_id=course.assignment,
            required=True,
        )
        assignment_score = None
        latest_activity = finish
        if path in ("graduate", "submitted", "returned", "late", "failed"):
            submitted = at + span * 0.89
            if path == "late":
                submitted = max(
                    course.due + timedelta(hours=self.rng.randint(1, 76)), submitted
                )
            state = {
                "graduate": "GRADED",
                "returned": "RETURNED",
                "late": "LATE",
                "submitted": "SUBMITTED",
                "failed": "GRADED",
            }[path]
            if state == "SUBMITTED" and course.due and submitted > course.due:
                state = "LATE"
            assignment_score = self.submission(
                course,
                person,
                answers,
                submitted,
                state,
                hours > 34 and self.rng.random() < 0.23,
            )
            latest_activity = max(finish, submitted + timedelta(hours=4))
        grades = (quiz_score, exam_score, assignment_score)
        if all(score is not None and score >= 70 for score in grades):
            final = (
                sum(score * weight for score, weight in zip(grades, [25, 35, 40])) / 100
            )
            if lesson_count >= 5 and final >= course.passing and status == "ACTIVE":
                status = "COMPLETED"
                issued = latest_activity + timedelta(minutes=5)
                self.completions[cid, uid] = issued
                self.certificate(course, person, eid, issued, self.rng.random() < 0.011)
        if status in ("CANCELLED", "SUSPENDED"):
            self.audit(
                "ENROLLMENT_CHANGED",
                self.admin.id,
                eid,
                finish,
                {
                    "status": status,
                    "reason": "Peserta beralih ke angkatan berikutnya."
                    if status == "CANCELLED"
                    else "Keanggotaan institusi sedang diverifikasi.",
                },
            )
        if (
            status == "ACTIVE"
            and course.due
            and course.due < self.now - timedelta(days=2)
            and at < course.due - timedelta(days=1)
            and self.rng.random() < 0.59
        ):
            sent = course.due - timedelta(hours=21)
            self.add("sent_reminders", user_id=uid, item_id=course.assignment)
            self.notice(
                uid,
                f"Pengingat tenggat proyek {course.case.title}.",
                "/learn/" + cid,
                sent,
            )
        self.add(
            "enrollments",
            id=eid,
            user_id=uid,
            course_id=cid,
            status=status,
            created_at=at,
            last_lesson_id=course.lessons[lesson_count - 1][0]
            if lesson_count
            else None,
            passing_score=course.passing,
            sequential=course.sequential,
        )
        return status

    def cohorts(self):
        demo_student = self.existing["demo"].get("STUDENT")
        public_people = self.students[1:]
        if demo_student:
            public_people = [*public_people, demo_student]
        for index, course in enumerate(self.courses):
            if course.status not in ("PUBLISHED", "ARCHIVED") or course.price:
                continue
            limit = 105 if index == 0 else self.rng.randrange(26, 83)
            if course.prerequisite:
                candidates = [
                    p
                    for p in public_people
                    if (course.prerequisite.id, p.id) in self.completions
                ]
            else:
                candidates = self.rng.sample(public_people, limit)
            featured = (
                course.status == "PUBLISHED"
                and index % 3 != 2
                and not course.prerequisite
            )
            if featured:
                candidates = [p for p in [self.student, demo_student] if p] + [
                    p for p in candidates if p != demo_student and p != self.student
                ]
            members = []
            for person in candidates:
                earliest = max(course.published, person.created)
                latest = self.now - timedelta(
                    days=4 if course.status == "ARCHIVED" else 1
                )
                access, last = self.account_access.get(person.id, ("ACTIVE", None))
                if access != "ACTIVE":
                    latest = min(latest, last)
                if course.prerequisite:
                    earliest = max(
                        earliest,
                        self.completions[course.prerequisite.id, person.id]
                        + timedelta(hours=5),
                    )
                if latest - earliest < timedelta(hours=36):
                    continue
                fresh = self.rng.random() < 0.31
                if fresh:
                    earliest = max(
                        earliest, latest - timedelta(days=self.rng.randrange(3, 15))
                    )
                joined = (
                    earliest
                    + (latest - earliest - timedelta(hours=32)) * self.rng.random()
                )
                if person in (self.student, demo_student) and featured:
                    mode = (
                        "graduate"
                        if index == 0 or (index % 5 in (0, 1) and not course.due)
                        else "working"
                    )
                    if index in (3, 12, 18):
                        mode = "review"
                else:
                    paths = [
                        "graduate",
                        "working",
                        "new",
                        "submitted",
                        "returned",
                        "review",
                        "failed",
                        "SUSPENDED",
                        "CANCELLED",
                    ]
                    weights = (
                        [36, 22, 10, 10, 5, 6, 7, 2, 2]
                        if not fresh
                        else [19, 31, 17, 11, 6, 7, 5, 2, 2]
                    )
                    mode = self.rng.choices(paths, weights)[0]
                if (
                    course.due
                    and course.due < latest
                    and self.rng.random() < 0.13
                    and joined < course.due
                ):
                    mode = "late"
                if access != "ACTIVE":
                    mode = "SUSPENDED" if access == "BLOCKED" else "CANCELLED"
                status = self.enrollment(course, person, joined, latest, mode)
                if status in ("ACTIVE", "COMPLETED"):
                    members.append((person, joined))
            if members:
                self.community(course, members)

    def community(self, course, members):
        c = course.case
        variants = [
            (
                "Pertanyaan sebelum mengerjakan latihan",
                f"Setelah membaca bahwa {c.evidence}, saya ragu memilih kelompok pembanding. Apa yang sebaiknya dicatat agar dua kelompok bisa dibandingkan?",
                "Mulai dari rentang waktu dan kejadian yang sama. Jika ada pengecualian, catat jumlahnya dan alasannya.",
            ),
            (
                "Contoh pencatatan dari tempat kerja",
                f"Saya mencoba menerapkan ide untuk {c.action} di tim sendiri. Hasil pagi dan sore cukup berbeda. Adakah yang pernah memisahkan keduanya dalam laporan?",
                "Pisahkan jam kerja terlebih dulu, lalu lihat apakah perbedaan masih muncul pada volume yang serupa.",
            ),
            (
                "Minta masukan untuk proyek praktik",
                f"Saya sedang menyiapkan {c.output}. Rekomendasi sudah ada, tetapi ukuran keberhasilannya terasa terlalu umum. Apa yang masih perlu diperjelas?",
                "Hubungkan ukurannya dengan situasi awal. Sebutkan juga batas waktu dan sumber data yang akan dipakai saat tinjauan.",
            ),
            (
                "Apa yang perlu ditulis di bagian asumsi?",
                f"Dari kasus ini saya mencatat bahwa {c.evidence}. Saya khawatir membandingkan hasil tanpa penjelasan tentang perubahan kondisi operasional.",
                "Tulis asumsi yang berpengaruh pada tindakan. Jelaskan juga apa yang akan Anda cek bila asumsi itu keliru.",
            ),
            (
                "Hasil uji coba setelah satu pekan",
                f"Kami baru membahas {c.output} di tim. Ternyata tim lain mencatat kondisi awal dengan definisi berbeda. Saya menambahkan catatan definisi pada versi berikutnya.",
                "Coba sertakan satu contoh yang masuk dan satu contoh yang dikecualikan. Cara itu membantu tim lain membaca ringkasannya.",
            ),
            (
                "Sesudah penilaian: merapikan bukti",
                f"Saya menindaklanjuti masukan pengajar dengan mencoba {c.action}. Untuk ringkasan, apakah cukup mencatat contoh keputusan yang berubah?",
                "Sertakan bukti sebelum dan sesudah serta perubahan keputusan. Simpan rincian tambahan sebagai lampiran.",
            ),
        ]
        count = min(len(variants), max(3, (len(members) + 4) // 10))
        selected = self.rng.sample(members, min(len(members), count))
        for i, (person, joined) in enumerate(selected):
            heading, content, reply = variants[i]
            tid = key("thread", course.id, i)
            created = joined + (
                self.now - joined - timedelta(hours=19)
            ) * self.rng.uniform(0.21, 0.71)
            closed = i == 5 and self.rng.random() < 0.29
            self.add(
                "threads",
                id=tid,
                course_id=course.id,
                user_id=person.id,
                title=heading,
                content=content,
                pinned=i == 0,
                locked=closed,
                created_at=created,
            )
            for j, (author, body) in enumerate(
                [
                    (course.instructor, reply),
                    (
                        person,
                        self.rng.choice(
                            [
                                "Baik, saya akan coba di satu bagian dahulu dan melampirkan cara ukurnya.",
                                "Saya sudah memperbarui catatan untuk menyertakan pembanding. Terima kasih atas masukannya.",
                                "Saya akan menambahkan konteks dari catatan shift, lalu bandingkan lagi sebelum menyimpulkan.",
                            ]
                        ),
                    ),
                ]
            ):
                at = created + timedelta(hours=3 + j * 6)
                self.add(
                    "posts",
                    id=key("post", tid, j),
                    thread_id=tid,
                    user_id=author.id,
                    content=body,
                    created_at=at,
                )
                if j == 0:
                    self.notice(
                        person.id,
                        f"{course.instructor.name} membalas diskusi “{heading}”.",
                        "/learn/" + course.id,
                        at,
                    )
        if len(members) >= 4:
            self.report(course, members)

    def report(self, course, members):
        reason, resolved = self.rng.choice(
            [
                ("Topik ini berisi promosi di luar pembahasan kelas.", True),
                (
                    "Mohon cek apakah ringkasan ini mengulang thread yang sudah disematkan.",
                    False,
                ),
                (
                    "Judul dan isi berbeda. Mohon pindahkan atau perjelas topiknya.",
                    False,
                ),
                ("Posting ini berulang dan mengganggu pencarian diskusi.", True),
            ]
        )
        (writer, joined), (reporter, reporter_joined) = self.rng.sample(members, 2)
        tid = key("thread", course.id, "reported")
        created = max(joined, reporter_joined) + timedelta(hours=10)
        tid_title = (
            "Berbagi agenda di luar kelas"
            if resolved
            else "Catatan tambahan untuk proyek"
        )
        content = (
            "Ada agenda pertemuan komunitas akhir pekan ini. Saya bagikan dulu di sini untuk yang berminat."
            if resolved
            else f"Saya menuliskan kembali gagasan untuk {course.case.output}. "
            "Kalau sudah ada utas yang sama, saya akan memindahkan ringkasannya."
        )
        self.add(
            "threads",
            id=tid,
            course_id=course.id,
            user_id=writer.id,
            title=tid_title,
            content=content,
            locked=resolved,
            hidden=resolved,
            created_at=created,
        )
        self.add(
            "content_reports",
            id=key("report", tid),
            user_id=reporter.id,
            thread_id=tid,
            reason=reason,
            status="RESOLVED" if resolved else "OPEN",
            created_at=created + timedelta(hours=5),
        )
        if resolved:
            self.audit(
                "THREAD_MODERATED",
                self.editor.id,
                tid,
                created + timedelta(hours=8),
                {"reason": reason, "hidden": True, "locked": True},
            )
        else:
            self.notice(
                self.admin.id,
                f"Laporan diskusi menunggu telaah di {course.case.title}.",
                "/admin",
                created + timedelta(hours=5),
            )
            demo_admin = self.existing["demo"].get("ADMIN")
            if demo_admin:
                self.notice(
                    demo_admin.id,
                    f"Laporan diskusi baru di {course.case.title}.",
                    "/admin",
                    max(
                        created + timedelta(hours=5),
                        min(self.now, demo_admin.created + timedelta(hours=3)),
                    ),
                )

    def generate(self):
        self.people()
        self.catalog()
        self.cohorts()
        latest = {}
        for table, user_field, date_field in (
            ("enrollments", "user_id", "created_at"),
            ("attempts", "user_id", "submitted_at"),
            ("submissions", "user_id", "submitted_at"),
            ("threads", "user_id", "created_at"),
            ("posts", "user_id", "created_at"),
            ("content_reports", "user_id", "created_at"),
            ("audit_log", "actor_id", "created_at"),
        ):
            for row in self.rows[table]:
                uid, at = row[user_field], row[date_field]
                if uid and at and (uid not in latest or at > latest[uid]):
                    latest[uid] = at
        enrollment_owners = {
            row["id"]: row["user_id"] for row in self.rows["enrollments"]
        }
        for row in self.rows["lesson_progress"]:
            uid = enrollment_owners[row["enrollment_id"]]
            at = row["completed_at"]
            if uid not in latest or at > latest[uid]:
                latest[uid] = at
        for user in self.rows["users"]:
            last = latest.get(user["id"])
            if last and (user["last_active"] is None or last > user["last_active"]):
                user["last_active"] = last
        self.add(
            "audit_log",
            id=key("import"),
            actor_id=self.admin.id,
            action="OPERATIONAL_DATA_IMPORTED",
            object_id=None,
            detail={"dataset": DATASET, "synthetic": True, "scope": "local"},
            created_at=self.now,
        )

    def statement(self, checks=None):
        sql = [
            "BEGIN;",
            "SET LOCAL lock_timeout = '10s';",
            "SELECT pg_advisory_xact_lock(647812029);",
        ]
        for table in (
            "users",
            "categories",
            "courses",
            "files",
            "prerequisites",
            "modules",
            "lessons",
            "assessments",
            "assignments",
            "enrollments",
            "enrollment_items",
            "lesson_progress",
            "attempts",
            "submissions",
            "submission_versions",
            "threads",
            "posts",
            "content_reports",
            "certificates",
            "notifications",
            "audit_log",
            "sent_reminders",
        ):
            batches = defaultdict(list)
            for row in self.rows[table]:
                batches[tuple(row)].append(row.values())
            for fields, rows in batches.items():
                sql.append(f"COPY {table} ({','.join(fields)}) FROM STDIN;")
                sql.extend("\t".join(map(copy_field, row)) for row in rows)
                sql.append("\\.")
            if table == "files" and self.thumbnails:
                pairs = ",\n".join(
                    f"('{cid}', '{fid}')" for cid, fid in self.thumbnails
                )
                sql.append(
                    "UPDATE courses c SET thumbnail_id = files.file_id "
                    "FROM (VALUES\n"
                    + pairs
                    + "\n) files(course_id, file_id) WHERE c.id = files.course_id;"
                )
        sql.append(
            "CREATE TEMP TABLE operational_scope(id varchar(36) PRIMARY KEY) ON COMMIT DROP;"
        )
        sql.append("COPY operational_scope (id) FROM STDIN;")
        sql.extend(c.id for c in self.courses)
        sql.append("\\.")
        if checks is None:
            checks = (ROOT / "scripts" / "check_operational.sql").read_text(
                encoding="utf-8"
            )
        sql.append(checks)
        sql.append("COMMIT;")
        return "\n".join(sql) + "\n"


def existing_data(database):
    query = """
        SELECT json_build_object(
          'demo', (SELECT coalesce(json_object_agg(role, row_to_json(u)), '{}'::json)
                   FROM (SELECT id, role, name, created_at FROM users
                         WHERE status='ACTIVE' AND (role,email) IN (
                           ('ADMIN','admin@edusphere.local'), ('INSTRUCTOR','pengajar@edusphere.local'),
                           ('STUDENT','peserta@edusphere.local'))) u),
          'categories', (SELECT coalesce(json_object_agg(name, id), '{}'::json) FROM categories WHERE NOT archived)
        );
    """
    existing = json.loads(sql(query, database))
    existing["demo"] = {
        role: Person(
            user["id"], user["name"], datetime.fromisoformat(user["created_at"])
        )
        for role, user in existing["demo"].items()
    }
    return existing


def original_rows(database):
    tables = sql(
        "SELECT tablename FROM pg_tables WHERE schemaname='public' ORDER BY tablename;",
        database,
    ).splitlines()
    query = " UNION ALL\n".join(
        f"SELECT '{table}' || '|' || md5(row_to_json(r)::text) FROM {table} r"
        for table in tables
        if re.fullmatch(r"[a-z_]+", table) and table != "flyway_schema_history"
    )
    return Counter(sql(query + ";", database).splitlines())


STAGE_ENV = 'target=/app/data/files; stage="$target/.edusphere-operational-$1"; '
STAGE_FILES = (
    STAGE_ENV
    + """
mkdir "$stage"
tar -xf - -C "$stage"
for file in "$stage"/*; do
    name=${file##*/}
    test ! -e "$target/$name"
done
for file in "$stage"/*; do
    ln "$file" "$target/${file##*/}"
done
"""
)
CLEAN_STAGE = (
    STAGE_ENV
    + """
test -d "$stage" || exit 0
for file in "$stage"/*; do
    test -f "$file" || continue
    name=${file##*/}
    if test "$2" = rollback && test "$file" -ef "$target/$name"; then
        rm "$target/$name"
    fi
    rm "$file"
done
rmdir "$stage"
"""
)


def store_assets(assets, stage):
    archive = BytesIO()
    with tarfile.open(fileobj=archive, mode="w") as tar:
        for name, contents in assets.items():
            info = tarfile.TarInfo(name)
            info.size = len(contents)
            info.mode = 0o644
            tar.addfile(info, BytesIO(contents))
    run(
        "exec",
        "-T",
        "backend",
        "sh",
        "-ceu",
        STAGE_FILES,
        "--",
        stage,
        data=archive.getvalue(),
    )


def commit_batch(dataset, database, marker, checks=None):
    stage = token_urlsafe(18)
    cleanup = ("exec", "-T", "backend", "sh", "-ceu", CLEAN_STAGE, "--", stage)
    try:
        store_assets(dataset.assets, stage)
        sql(dataset.statement(checks), database)
    except Exception:
        committed = sql(marker, database).strip() == "1"
        run(*cleanup, "commit" if committed else "rollback")
        raise
    run(*cleanup, "commit")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--apply", action="store_true", help="Commit to the local edusphere database."
    )
    parser.add_argument(
        "--check-sql",
        type=Path,
        help="Write the validation SQL and exit without importing.",
    )
    opts = parser.parse_args()
    database = "edusphere"
    if opts.check_sql:
        titles = [
            line.split("|")[1]
            for line in (ROOT / "scripts" / "operational_curriculum.txt")
            .read_text(encoding="utf-8")
            .splitlines()
            if line and not line.startswith("#")
        ]
        ids = ", ".join(f"'{key('course', title)}'" for title in titles)
        scope = f"CREATE TEMP TABLE operational_scope AS SELECT id FROM courses WHERE id IN ({ids});\n"
        opts.check_sql.write_text(
            scope
            + (ROOT / "scripts" / "check_operational.sql").read_text(encoding="utf-8"),
            encoding="utf-8",
        )
        return
    marker = f"SELECT count(*) FROM audit_log WHERE id='{key('import')}';"
    if sql(marker, database).strip() == "1":
        print("Dataset telah diimpor. Tidak ada perubahan.")
        return
    print("Menyiapkan data kursus, riwayat belajar, dan berkas.", flush=True)
    dataset = Dataset(existing_data(database))
    dataset.generate()
    print(
        json.dumps(
            {name: len(rows) for name, rows in sorted(dataset.rows.items())}, indent=2
        ),
        flush=True,
    )
    if not opts.apply:
        return
    if ACCOUNT_FILE.exists():
        raise RuntimeError(f"Berkas kredensial sudah ada: {ACCOUNT_FILE}")
    previous = original_rows(database)
    ACCOUNT_FILE.parent.mkdir(exist_ok=True)
    with ACCOUNT_FILE.open("x", encoding="utf-8") as output:
        json.dump(dataset.accounts, output, indent=2)
    try:
        commit_batch(dataset, database, marker)
    except Exception:
        if sql(marker, database).strip() != "1":
            ACCOUNT_FILE.unlink()
        raise
    missing = previous - original_rows(database)
    if missing:
        changes = Counter()
        for row, count in missing.items():
            changes[row.split("|", 1)[0]] += count
        raise RuntimeError(
            f"Periksa perubahan baris sebelum/sesudah impor: {dict(changes)}"
        )
    print(
        f"Database terisi. Seluruh {sum(previous.values())} baris sebelumnya tetap identik."
    )
    print(f"Kredensial akun pemeriksaan lokal: {ACCOUNT_FILE.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
