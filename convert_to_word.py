import docx
from docx.shared import Pt
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.section import WD_SECTION
from docx import Document
import sys

def create_word_document(input_file, output_file):
    # 读取Markdown文件内容
    with open(input_file, 'r', encoding='utf-8') as f:
        content = f.read()

    # 创建新的Word文档
    doc = Document()

    # 设置默认字体
    style = doc.styles['Normal']
    font = style.font
    font.name = 'Times New Roman'
    font.size = Pt(12)

    # 分割内容为段落
    paragraphs = content.split('\n\n')

    for para in paragraphs:
        if para.strip() == '':
            continue

        # 处理标题
        if para.startswith('# '):
            # 一级标题
            p = doc.add_paragraph()
            run = p.add_run(para[2:].strip())
            run.bold = True
            run.font.size = Pt(16)
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER

        elif para.startswith('## '):
            # 二级标题
            p = doc.add_paragraph()
            run = p.add_run(para[3:].strip())
            run.bold = True
            run.font.size = Pt(14)

        elif para.startswith('### '):
            # 三级标题
            p = doc.add_paragraph()
            run = p.add_run(para[4:].strip())
            run.bold = True
            run.font.size = Pt(12)

        elif para.startswith('|') and '|' in para[1:]:
            # 表格处理
            lines = para.strip().split('\n')
            if len(lines) >= 2:
                # 创建表格
                table = doc.add_table(rows=len(lines), cols=0)
                # 从第一行获取列数
                headers = lines[0].strip('|').split('|')
                table.add_column()
                for i, header in enumerate(headers):
                    if i > 0:
                        table.add_column()

                # 添加表格内容
                for i, line in enumerate(lines):
                    if line.strip() == '':
                        continue
                    cells = line.strip('|').split('|')
                    row = table.add_row().cells
                    for j, cell in enumerate(cells):
                        if j < len(row):
                            row[j].text = cell.strip()

        elif para.startswith('- [ ]') or para.startswith('- [x]'):
            # 任务列表项
            p = doc.add_paragraph()
            run = p.add_run(para[5:].strip())
            run.font.size = Pt(12)

        elif para.startswith('- ') or para.startswith('* '):
            # 无序列表
            p = doc.add_paragraph()
            run = p.add_run(para[2:].strip())
            run.font.size = Pt(12)

        else:
            # 普通段落
            p = doc.add_paragraph()
            run = p.add_run(para.strip())
            run.font.size = Pt(12)

    # 保存文档
    doc.save(output_file)
    print(f"成功生成Word文档: {output_file}")

if __name__ == "__main__":
    if len(sys.argv) != 3:
        print("使用方法: python convert_to_word.py <输入的Markdown文件> <输出的Word文件>")
        sys.exit(1)

    input_file = sys.argv[1]
    output_file = sys.argv[2]

    create_word_document(input_file, output_file)