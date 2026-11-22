# -*- coding: utf-8 -*-
import unicodedata, re, fitz

SRC = r"src\main\resources\MyPetStore-PRD.pdf"
OUT = r"MyPetStore-PRD.md"

def clean(s):
    s = unicodedata.normalize("NFKC", s)
    s = s.replace("\u2ec5", "见").replace("\u2ecb", "车").replace("\u2eda", "页")
    # 归一化空白
    s = s.replace("\u00a0", " ")
    return s

CHAPTERS = [
    "1 文档信息与阅读约定", "2 产品背景与目标", "3 版本范围与约束",
    "4 信息架构与原型映射", "5 关键业务流程", "6 用户端详细功能需求",
    "7 管理端详细功能需求", "8 核心业务规则与状态", "9 数据需求与数据生命周期",
    "10 交互规范与非功能需求", "11 验收标准与需求追踪", "12 开发阶段与交付",
    "13 原型差异与修订清单", "14 统一业务口径", "15 提交要求与完成检查",
]
CH_SET = {clean(c) for c in CHAPTERS}

def is_cell(cx, cy, tables):
    for tb in tables:
        x0, y0, x1, y1 = tb
        if x0 - 2 <= cx <= x1 + 2 and y0 - 2 <= cy <= y1 + 2:
            return True
    return False

def md_escape(cell):
    if cell is None:
        return ""
    t = clean(str(cell)).strip()
    t = t.replace("\n", "<br>").replace("|", "\\|")
    return t

def render_table(rows):
    rows = [[md_escape(c) for c in r] for r in rows]
    rows = [r for r in rows if any(c for c in r)]
    if not rows:
        return ""
    ncol = max(len(r) for r in rows)
    for r in rows:
        while len(r) < ncol:
            r.append("")
    lines = []
    lines.append("| " + " | ".join(rows[0]) + " |")
    lines.append("| " + " | ".join(["---"] * ncol) + " |")
    for r in rows[1:]:
        lines.append("| " + " | ".join(r) + " |")
    return "\n".join(lines)

def classify_heading(text):
    t = text.strip()
    if t in CH_SET:
        return "## " + t
    m = re.match(r"^(\d{1,2}\.\d{1,2})\s+(\S.*)$", t)
    if m:
        return "### " + t
    return None

doc = fitz.open(SRC)
out = []
out.append("# MyPetStore 项目需求规约 PRD\n")

for pno in range(doc.page_count):
    page = doc[pno]
    tables = []
    tbl_objs = []
    try:
        finder = page.find_tables()
        for t in finder.tables:
            tables.append(t.bbox)
            tbl_objs.append((t.bbox, t.extract()))
    except Exception:
        pass

    items = []  # (y, order, kind, content)

    d = page.get_text("dict")
    for b in d["blocks"]:
        if b.get("type") != 0:
            continue
        x0, y0, x1, y1 = b["bbox"]
        cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
        if is_cell(cx, cy, tables):
            continue
        text_lines = []
        for ln in b.get("lines", []):
            s = "".join(sp.get("text", "") for sp in ln.get("spans", []))
            text_lines.append(s)
        joined = "\n".join(text_lines)
        content = clean(joined).strip()
        if not content:
            continue
        items.append((y0, 0, "text", content))

    for bbox, rows in tbl_objs:
        md = render_table(rows)
        if md:
            items.append((bbox[1], 1, "table", md))

    items.sort(key=lambda x: (round(x[0], 1), x[1]))

    for y, order, kind, content in items:
        if kind == "table":
            out.append("\n" + content + "\n")
        else:
            first = content.split("\n")[0]
            h = classify_heading(first)
            if h and len(content.split("\n")) == 1:
                out.append("\n" + h + "\n")
            elif h:
                out.append("\n" + h + "\n")
                out.append(content.split("\n", 1)[1].strip() + "\n")
            else:
                out.append(content + "\n")

md_text = "\n".join(out)
md_text = re.sub(r"\n{3,}", "\n\n", md_text)
with open(OUT, "w", encoding="utf-8") as f:
    f.write(md_text)

print("WROTE", OUT, "chars=", len(md_text), "lines=", md_text.count(chr(10)) + 1)
