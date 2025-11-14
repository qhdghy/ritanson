# -*- coding: utf-8 -*-
import shutil
import os

path = os.path.join('miniprogram', 'assets', 'images', 'pages', '页面及功能补充介绍')
if os.path.exists(path):
    shutil.rmtree(path)
    print(f'已删除目录: {path}')
else:
    print(f'目录不存在: {path}')

