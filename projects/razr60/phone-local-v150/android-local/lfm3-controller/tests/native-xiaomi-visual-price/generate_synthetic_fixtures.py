#!/usr/bin/env python3
"""Construct five synthetic pages; never reads captured phone data."""
from pathlib import Path
import argparse,hashlib,json,xml.etree.ElementTree as E
PKG='com.xiaomi.shop'
VIEW='android.view.ViewGroup'
TEXT='android.widget.TextView'
def node(index,cls='android.widget.FrameLayout',box=(0,0,1000,2000),text='',description='',resource='',click=False,selected=False):
    attrs={'index':str(index),'text':text,'resource-id':resource,'class':cls,'package':PKG,'content-desc':description,
           'checkable':'false','checked':'false','clickable':str(click).lower(),'enabled':'true','focusable':'false',
           'focused':'false','scrollable':'false','long-clickable':'false','password':'false','selected':str(selected).lower(),
           'bounds':'[%d,%d][%d,%d]'%box,'drawing-order':str(index),'hint':''}
    return E.Element('node',attrs)
def root():return node(0)
def home():
    r=root();hp=PKG+'.plugin.homepage:id/'
    pager=node(0,'androidx.viewpager.widget.ViewPager',(0,0,1000,200),resource=hp+'home_3_vp');r.append(pager)
    entry=node(0,'android.widget.ViewSwitcher',(40,40,750,130),resource=hp+'switcher',click=True);pager.append(entry)
    hint=node(0,'android.widget.LinearLayout',(60,50,700,120),description='搜索合成测试商品');entry.append(hint)
    hint.append(node(0,TEXT,(80,65,600,100),text='合成测试商品',resource=PKG+':id/text'))
    pager.append(node(1,'android.widget.ImageView',(760,40,850,130),description='搜索',resource=hp+'searchIcon',click=True))
    r.append(node(1,TEXT,(20,1800,180,1860),text='首页',resource=hp+'main_view_nav_bar_text',selected=True))
    return r
def search(filled):
    r=root();toolbar=node(0,VIEW,(0,0,1000,180));r.append(toolbar)
    toggle=node(0,VIEW,(20,20,150,100),click=True);toolbar.append(toggle)
    toggle.append(node(0,VIEW,(20,20,40,40)));toggle.append(node(1,VIEW,(40,20,60,40)))
    toggle.append(node(2,TEXT,(60,40,130,80),text='搜索'))
    toolbar.append(node(1,'android.widget.EditText',(160,20,700,100),text='AX3000T' if filled else '',click=True))
    toolbar.append(node(2,VIEW,(700,20,710,100)))
    normal=node(3,VIEW,(720,20,900,100),click=True);toolbar.append(normal)
    normal.append(node(0,VIEW,(720,20,740,40)));normal.append(node(1,TEXT,(750,40,880,80),text='搜索'))
    return r
def results():
    r=root();header=node(0,VIEW,(0,0,1000,200));r.append(header)
    for i,text in enumerate(('综合','销量','价格')):header.append(node(i,TEXT,(20+i*200,40,180+i*200,100),text=text))
    card=node(1,VIEW,(40,300,900,900),click=True);r.append(card);group=node(0,VIEW,(50,310,880,880));card.append(group)
    for i,text,box in [(0,'Xiaomi路由器AX3000T',(60,320,700,360)),(1,'￥',(60,430,80,480)),
                       (2,'159',(85,430,200,480)),(3,'¥199',(210,430,300,480))]:group.append(node(i,TEXT,box,text=text))
    return r
def detail():
    r=root();block=node(0,VIEW,(40,250,900,900));r.append(block)
    pricegroup=node(0,VIEW,(50,300,850,480));block.append(pricegroup)
    pricegroup.append(node(0,VIEW,(60,320,750,400),description='159元划线价199元'))
    titlegroup=node(1,VIEW,(50,500,850,650));block.append(titlegroup)
    titlegroup.append(node(0,TEXT,(60,520,750,560),text='Xiaomi路由器AX3000T'))
    r.append(node(1,TEXT,(40,1700,400,1800),text='加入购物车',click=True))
    r.append(node(2,TEXT,(450,1700,900,1800),text='立即购买',click=True))
    return r
def generate(out):
    out=Path(out);out.mkdir(parents=True,exist_ok=False);rows=[]
    for name,value in [('home.xml',home()),('search-entry.xml',search(False)),('suggestions.xml',search(True)),('results.xml',results()),('detail.xml',detail())]:
        tree=E.Element('hierarchy',{'rotation':'0'});tree.append(value);E.indent(tree,space='  ')
        raw=E.tostring(tree,encoding='utf-8',xml_declaration=True)+b'\n';(out/name).write_bytes(raw)
        rows.append({'name':name,'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest(),'nodes':sum(1 for _ in value.iter('node'))})
    manifest={'schema':'hepta.xiaomi-visual-price.synthetic-pages.v1','constructed_from_literal_test_data':True,
              'phone_data_read':False,'capture_or_android_runtime_claimed':False,'live_price_claimed':False,
              'amount_is_arbitrary_test_value':'159','files':rows}
    (out/'MANIFEST.json').write_text(json.dumps(manifest,indent=2)+'\n');return rows
if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--out',type=Path,required=True);a=p.parse_args()
    print(json.dumps(generate(a.out)))
