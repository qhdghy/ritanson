#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
导航按钮图标生成脚本
生成81×81px的透明PNG图标，包含红色（未选中）和绿色（选中）两种状态的文字图标
"""

import sys
import os
import io

# 设置输出编码为UTF-8，避免Windows控制台编码问题
if sys.platform == 'win32':
    sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8', errors='replace')
    sys.stderr = io.TextIOWrapper(sys.stderr.buffer, encoding='utf-8', errors='replace')

from PIL import Image, ImageDraw, ImageFont

def generate_icon(text, color, output_path, size=110):
    """
    生成单个图标
    
    Args:
        text: 要显示的文字
        color: 文字颜色（如 'red' 或 'green'）
        output_path: 输出文件路径
        size: 图片尺寸（默认81×81px）
    """
    # 创建透明背景图片（RGBA模式）
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    
    # 尝试加载字体（优先使用粗体字体）
    # Windows系统常见中文字体路径（粗体优先，黑体优先因为更可靠）
    font_paths = [
        'C:/Windows/Fonts/simhei.ttf',     # 黑体（粗体效果，更可靠）
        'C:/Windows/Fonts/simsun.ttc',     # 宋体（备选，也可靠）
        'C:/Windows/Fonts/msyhbd.ttc',     # 微软雅黑 Bold（粗体）
        'C:/Windows/Fonts/msyh.ttc',       # 微软雅黑（备选）
        '/System/Library/Fonts/PingFang.ttc',  # macOS
        '/usr/share/fonts/truetype/wqy/wqy-microhei.ttc',  # Linux
    ]
    
    font = None
    font_path_used = None
    font_size = 30  # 增大字体大小以适应更大的图标尺寸
    
    # 尝试加载字体
    for font_path in font_paths:
        if os.path.exists(font_path):
            try:
                if font_path.endswith('.ttc'):
                    # TTC字体文件可能有多个字体变体，尝试不同的索引
                    # 对于微软雅黑：index=0通常是常规体，需要找到粗体
                    if 'msyhbd' in font_path.lower():
                        # 微软雅黑粗体，尝试索引
                        for idx in range(3):  # 尝试前3个索引
                            try:
                                test_font = ImageFont.truetype(font_path, font_size, index=idx)
                                # 测试字体是否能正确渲染中文
                                test_bbox = draw.textbbox((0, 0), text, font=test_font)
                                if test_bbox and test_bbox[2] > 0:  # 如果能正确渲染
                                    font = test_font
                                    font_path_used = font_path
                                    print(f"使用字体: {font_path} (index={idx})")
                                    break
                            except:
                                continue
                    else:
                        # 其他TTC文件，尝试索引0
                        font = ImageFont.truetype(font_path, font_size, index=0)
                        font_path_used = font_path
                        print(f"使用字体: {font_path}")
                else:
                    # TTF文件，直接加载
                    font = ImageFont.truetype(font_path, font_size)
                    font_path_used = font_path
                    print(f"使用字体: {font_path}")
                
                if font:
                    # 验证字体是否能正确显示中文
                    test_bbox = draw.textbbox((0, 0), text, font=font)
                    if test_bbox and (test_bbox[2] - test_bbox[0]) > 0:
                        break
                    else:
                        font = None
            except Exception as e:
                print(f"尝试加载字体 {font_path} 失败: {e}")
                continue
    
    # 如果找不到系统字体，使用默认字体
    if font is None:
        try:
            font = ImageFont.load_default()
            print("使用默认字体")
        except:
            print("警告: 无法加载字体，将使用系统默认字体")
    
    # 计算文字位置（居中）
    if font:
        # 获取文字边界框
        bbox = draw.textbbox((0, 0), text, font=font)
        text_width = bbox[2] - bbox[0]
        text_height = bbox[3] - bbox[1]
    else:
        # 如果没有字体，估算文字大小
        text_width = len(text) * 12
        text_height = 20
    
    # 计算居中位置
    x = (size - text_width) // 2
    y = (size - text_height) // 2
    
    # 如果文字太大，缩小字体
    if text_width > size - 10 or text_height > size - 10:
        font_size = int(font_size * 0.7)
        if font and font_path_used:
            try:
                if font_path_used.endswith('.ttc'):
                    font = ImageFont.truetype(font_path_used, font_size, index=0)
                else:
                    font = ImageFont.truetype(font_path_used, font_size)
                bbox = draw.textbbox((0, 0), text, font=font)
                text_width = bbox[2] - bbox[0]
                text_height = bbox[3] - bbox[1]
                x = (size - text_width) // 2
                y = (size - text_height) // 2
            except:
                pass
    
    # 定义颜色
    if color == 'red':
        text_color = (255, 50, 50, 255)  # 红色，带透明度
    elif color == 'green':
        text_color = (50, 255, 50, 255)  # 绿色，带透明度
    else:
        text_color = (255, 255, 255, 255)  # 默认白色
    
    # 绘制文字（添加描边效果，增强可读性）
    # 先绘制黑色描边
    outline_color = (0, 0, 0, 200)  # 半透明黑色描边
    for dx in [-1, 0, 1]:
        for dy in [-1, 0, 1]:
            if dx == 0 and dy == 0:
                continue
            draw.text((x + dx, y + dy), text, font=font, fill=outline_color)
    
    # 再绘制主文字
    draw.text((x, y), text, font=font, fill=text_color)
    
    # 保存图片（确保保持透明背景）
    # 确保图片是RGBA模式
    if img.mode != 'RGBA':
        img = img.convert('RGBA')
    
    # 确保所有像素的alpha通道正确（背景应该是完全透明的）
    # 创建一个新的RGBA图片，确保透明背景
    final_img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    final_img.paste(img, (0, 0), img)  # 使用img作为mask，保持透明度
    
    # 保存图片，使用PNG格式，确保透明度信息保留
    final_img.save(output_path, 'PNG', optimize=False)
    
    # 验证保存后的图片模式
    verify_img = Image.open(output_path)
    if verify_img.mode != 'RGBA':
        # 如果仍然不是RGBA，强制转换
        verify_img = verify_img.convert('RGBA')
        verify_img.save(output_path, 'PNG', optimize=False)
        verify_img = Image.open(output_path)
    
    print(f"生成图标: {output_path} ({size}×{size}px, 模式: {verify_img.mode})")


def main():
    """主函数"""
    # 不再需要参数，直接生成4个按钮的图标
    
    # 获取输出目录（docs目录）
    script_dir = os.path.dirname(os.path.abspath(__file__))
    project_root = os.path.dirname(script_dir)
    output_dir = os.path.join(project_root, 'docs')
    
    # 如果docs目录不存在，创建它
    if not os.path.exists(output_dir):
        os.makedirs(output_dir)
        print(f"创建输出目录: {output_dir}")
    
    # 定义按钮文字和对应的文件名
    button_config = [
        ('首页', 'home'),
        ('一番赏', 'fanfare'),
        ('无限赏', 'infinite'),
        ('我的', 'mine'),
    ]
    
    # 如果提供了命令行参数，使用参数
    if len(sys.argv) > 1:
        # 尝试解析参数
        texts = []
        for arg in sys.argv[1:]:
            try:
                # 尝试UTF-8解码
                if isinstance(arg, bytes):
                    texts.append(arg.decode('utf-8'))
                else:
                    texts.append(arg)
            except:
                pass
        
        # 如果参数是有效的，使用参数；否则使用默认配置
        if texts:
            # 如果参数是英文键名，映射到中文
            name_map = {name: text for text, name in button_config}
            name_map.update({text: text for text, _ in button_config})
            
            for text in texts:
                if text in name_map:
                    text = name_map[text]
                button_config = [(t, n) for t, n in button_config if t == text]
                if not button_config:
                    button_config = [(text, text.lower())]
    
    # 处理每个按钮
    for text, name in button_config:
        print(f"\n处理文字: {text}")
        
        # 生成红色图标（未选中状态）
        red_filename = f"nav_{name}_1.png"
        red_path = os.path.join(output_dir, red_filename)
        generate_icon(text, 'red', red_path)
        
        # 生成绿色图标（选中状态）
        green_filename = f"nav_{name}_2.png"
        green_path = os.path.join(output_dir, green_filename)
        generate_icon(text, 'green', green_path)
    
    print(f"\n完成！所有图标已保存到: {output_dir}")


if __name__ == '__main__':
    main()

