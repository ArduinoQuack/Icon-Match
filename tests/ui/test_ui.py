"""Optional rendered layout checks. Requires a Chromium-enabled environment.
Not included in the build host's completed checks when Chromium is unavailable.
"""
import json,pathlib,os,shutil
from playwright.sync_api import sync_playwright
root=pathlib.Path(__file__).resolve().parents[2]
fixture=json.loads((pathlib.Path(__file__).with_name('fixture.json')).read_text())
bridge="""<script>window.Native={request(action,raw){const p=JSON.parse(raw);setTimeout(()=>{if(action==='init'){IconMatch.receive({type:'catalog',apps:fixture.apps});IconMatch.receive({type:'state',...fixture.state});}if(action==='applyAll'){fixture.state.batch={total:6,applied:2,pending:4,attention:0,skipped:0,running:true,current:'PNC'};IconMatch.receive({type:'state',...fixture.state});}if(action==='references'){const icons=Array.from({length:121},(_,i)=>({id:'alternate_'+i,label:'Alternate '+i,category:'Alternates',icon:fixture.state.pncPreview})).filter(a=>!p.query||a.label.toLowerCase().includes(p.query));const end=Math.min(p.offset+60,icons.length);IconMatch.receive({type:'references',query:p.query,token:p.token,offset:p.offset,next:end,total:icons.length,icons:icons.slice(p.offset,end)});}if(action==='detail')IconMatch.receive({type:'detail',pkg:p.pkg,preview:fixture.state.pncPreview});},5)}};</script>"""
html=(root/'assets/index.html').read_text().replace('<script>', '<script>const fixture='+json.dumps(fixture)+'</script>'+bridge+'<script>',1)
with sync_playwright() as p:
 browser=p.chromium.launch(executable_path=os.environ.get("ICONMATCH_CHROMIUM") or shutil.which("chromium"))
 for width in (360,412,720):
  page=browser.new_page(viewport={'width':width,'height':880},device_scale_factor=1)
  page.set_content(html);page.locator('.app-row').first.wait_for()
  assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
  assert page.get_by_role('button',name='Apply to All',exact=True).is_visible()
  page.get_by_role('button',name='Apply to All',exact=True).click()
  page.get_by_role('button',name='Applying…',exact=True).wait_for()
  assert page.locator('.batch-title').inner_text()=='2 / 6 applied'
  assert page.get_by_role('button',name='Applying…',exact=True).is_disabled()
  assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
  if width==412:page.screenshot(path='/tmp/iconmatch-batch.png')
  page.locator('.app-row').first.click();page.locator('.preview-tile img').first.wait_for()
  bounds=page.locator('.sheet').bounding_box();assert bounds['y']>=0 and bounds['y']+bounds['height']<=881
  page.get_by_role('button',name='More',exact=True).click()
  assert page.get_by_role('button',name='Generate with AI').is_visible()
  page.get_by_role('button',name='Choose another icon').click()
  page.locator('.pick').first.wait_for()
  assert page.locator('.pick').count()==60
  page.get_by_role('button',name='Load more',exact=True).click()
  page.wait_for_function("document.querySelectorAll('.pick').length===120")
  page.get_by_role('textbox',name='Search OneGlass library').fill('alternate 120')
  page.wait_for_function("document.querySelectorAll('.pick').length===1")
  assert page.locator('.pick').inner_text().startswith('Alternate 120')
  assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
  if width==412:page.screenshot(path='/tmp/iconmatch-library.png')
  page.close()
 browser.close()
print('PASS: responsive batch progress, library pagination/search and sheet bounds at 360, 412 and 720px.')
