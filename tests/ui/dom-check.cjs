const fs=require('fs'),vm=require('vm'),assert=require('assert');
const {parseHTML}=require(process.env.ICONMATCH_DOM_MODULE||'linkedom');
const html=fs.readFileSync(process.argv[2],'utf8'),fixture=JSON.parse(fs.readFileSync(process.argv[3],'utf8'));
const {window}=parseHTML(html);window.setInterval=()=>0;window.scrollTo=()=>{};window.console=console;
const context=vm.createContext(window),doc=window.document,calls=[];let model=structuredClone(fixture.state);
const send=()=>window.IconMatch.receive(JSON.parse(JSON.stringify({type:'state',...model})));
window.Native={request(action,data){const p=JSON.parse(data);calls.push({action,p});setTimeout(()=>{
 if(action==='init'){window.IconMatch.receive({type:'catalog',apps:fixture.apps});send();}
 else if(action==='filters'){model.filters=p;send();}
 else if(action==='detail')window.IconMatch.receive({type:'detail',pkg:p.pkg,preview:model.pncPreview});
 else if(action==='references'){const all=[{id:'instagram',label:'Instagram',category:'Social',icon:fixture.apps[1].icon},{id:'not_installed_alt',label:'Not Installed Alt',category:'Alternatives',icon:fixture.apps[2].icon},{id:'other_design',label:'Other Design',category:'Alternatives',icon:fixture.apps[0].icon}].filter(a=>!p.query||(a.label+' '+a.category).toLowerCase().includes(p.query));const end=Math.min(p.offset+2,all.length);window.IconMatch.receive({type:'references',query:p.query,token:p.token,offset:p.offset,next:end,total:all.length,icons:all.slice(p.offset,end)});}
 else if(action==='applyAll'){model.batch={total:6,applied:0,pending:6,attention:0,skipped:0,running:true,current:''};send();}
 else if(action==='match'||action==='useIcon'||action==='generate'){model.items[p.pkg]={pkg:p.pkg,label:'PNC',status:'queued',kind:'AI logo',error:''};send();}
 else if(action==='saveConfig'){model.model=p.model;model.baseURL=p.baseURL;model.key=true;window.IconMatch.receive({type:'toast',message:'Saved',close:true});send();}
 else if(action==='auto'){model.auto=p.enabled;send();}
 else if(action==='lock'){model.items[p.pkg]={status:'locked'};send();}
 window.IconMatch.receive({type:'ack',request:p._request,action,ok:true});
 },5)}};
vm.runInContext(doc.querySelector('script').textContent,context);
const wait=()=>new Promise(r=>setTimeout(r,30));
const click=selector=>{const e=doc.querySelector(selector);assert(e,'Missing '+selector);assert(!e.disabled,'Disabled '+selector);e.click();};
(async()=>{
 await wait();assert.equal(doc.querySelector('h1').textContent,'Icon Match');assert(doc.querySelector('header .mark'));assert.equal(doc.querySelectorAll('.app-row').length,5);
 for(const text of ['Make every','A little more you','On your terms','THE ONEGLASS LOOK','Your home screen, finished','Try it with PNC'])assert(!html.includes(text),'Marketing content: '+text);
 assert(!doc.querySelector('[data-page="home"]'));assert(doc.querySelector('.app-row img'));
 click('[data-action="missing"]');await wait();assert.equal(doc.querySelectorAll('.app-row').length,5);
 click('[data-action="system"]');await wait();assert.equal(doc.querySelectorAll('.app-row').length,6);
 const search=doc.querySelector('#search');search.value='PNC';search.dispatchEvent(new window.Event('input',{bubbles:true}));assert.equal(doc.querySelectorAll('.app-row').length,1);
 click('.app-row');await wait();assert(!doc.querySelector('#overlay').hidden);assert.equal(doc.querySelectorAll('.previews img').length,2);assert(doc.querySelector('.more-actions').hidden);
 click('[data-action="more"]');click('[data-action="choose"]');await wait();assert.equal(doc.querySelectorAll('.pick img').length,2);
 assert.equal(doc.querySelector('#libraryMeta').textContent,'3 icons in OneGlass');click('[data-action="more-icons"]');await wait();assert.equal(doc.querySelectorAll('.pick').length,3);assert(doc.querySelector('#libraryMore').hidden);assert(doc.querySelector('[data-reference="not_installed_alt"]'),'Uninstalled app icon missing');
 const librarySearch=doc.querySelector('#referenceSearch');librarySearch.value='not installed';librarySearch.dispatchEvent(new window.Event('input',{bubbles:true}));await new Promise(r=>setTimeout(r,230));assert.equal(doc.querySelectorAll('.pick').length,1);assert(doc.querySelector('[data-reference="not_installed_alt"]'));
 const latest=calls.filter(c=>c.action==='references').at(-1);window.IconMatch.receive({type:'references',token:latest.p.token-1,query:'',offset:0,next:1,total:1,icons:[{id:'stale',label:'Stale'}]});assert(!doc.querySelector('[data-reference="stale"]'),'Stale search replaced current results');
 librarySearch.value='';librarySearch.dispatchEvent(new window.Event('input',{bubbles:true}));await new Promise(r=>setTimeout(r,230));click('[data-reference="not_installed_alt"]');assert(doc.querySelector('.preview-tile .matched'));click('[data-action="apply"]');await wait();assert(calls.some(c=>c.action==='useIcon'&&c.p.drawable==='not_installed_alt'));assert(doc.querySelector('[data-action="apply"]').disabled);
 click('[data-action="close"]');click('[data-page="activity"]');assert.equal(doc.querySelectorAll('.activity-row').length,1);
 model.items['com.pnc.ecommerce.mobile']={status:'apply_error',error:'SecurityException: Unable to find app for caller',detail:'connect-samsung-service\nRemote stack trace: test only'};send();click('.activity-row');await wait();assert.equal(doc.querySelector('.sheet-status').textContent,'Couldn’t apply icon');assert(!doc.querySelector('.sheet-body details').hasAttribute('open'));assert(doc.querySelector('pre').textContent.includes('Remote stack trace'));

 const diagnostic=doc.querySelector('.sheet-body details');diagnostic.setAttribute('open','');doc.querySelector('#sheetBody').scrollTop=77;doc.querySelector('pre').scrollTop=33;
 for(let n=0;n<12;n++)send();
 assert.equal(doc.querySelector('.sheet-body details'),diagnostic,'Polling replaced Details');assert(diagnostic.hasAttribute('open'),'Polling closed Details');assert.equal(doc.querySelector('#sheetBody').scrollTop,77);assert.equal(doc.querySelector('pre').scrollTop,33);
 model.items['com.pnc.ecommerce.mobile'].detail+=' updated';send();assert(doc.querySelector('.sheet-body details').hasAttribute('open'),'New diagnostics closed Details');assert.equal(doc.querySelector('#sheetBody').scrollTop,77);assert.equal(doc.querySelector('pre').scrollTop,33);
 click('[data-action="copy-details"]');assert(calls.some(c=>c.action==='copyDetails'&&c.p.pkg==='com.pnc.ecommerce.mobile'));
 model.items['com.pnc.ecommerce.mobile']={status:'generating',started:Date.now()-45000};send();assert(doc.querySelector('.sheet-status').textContent.includes('Drawing with GPT‑6.1 Sol'));assert(doc.querySelector('#elapsed').textContent.startsWith('0:4'));assert(doc.querySelector('[data-action="apply"]').disabled);
 model.items['com.pnc.ecommerce.mobile'].status='reviewing';send();assert(doc.querySelector('.sheet-status').textContent.includes('Checking the match'));
 model.items['com.pnc.ecommerce.mobile'].status='applying';send();assert(doc.querySelector('.sheet-status').textContent.includes('Applying'));
 model.items['com.pnc.ecommerce.mobile']={status:'apply_error',error:'service unavailable'};send();
 console.log('PASS: Details and scroll survive repeated polling and changed diagnostics; copy dispatch; drawing/review/apply stages and elapsed clock.');
 click('[data-action="close"]');click('[data-action="settings"]');assert.equal(doc.querySelector('#rootState').textContent,'Connected');assert(doc.querySelector('#page').textContent.includes('GPT‑6.1 Sol'));

 model.lastError='Connection check failed';send();const settingsDetails=doc.querySelector('#settingError details');settingsDetails.setAttribute('open','');for(let n=0;n<5;n++)send();assert.equal(doc.querySelector('#settingError details'),settingsDetails);assert(settingsDetails.hasAttribute('open'));
 model.lastError='Connection check failed again';send();assert(doc.querySelector('#settingError details').hasAttribute('open'));model.lastError='';send();
 click('[data-action="auto"]');await wait();assert.equal(doc.querySelector('#autoToggle').getAttribute('aria-checked'),'false');
 click('[data-action="import"]');assert(calls.some(c=>c.action==='import'));
 click('[data-action="config"]');doc.querySelector('#apiKey').value='test-placeholder-only';click('[data-action="save-config"]');await wait();assert(doc.querySelector('#overlay').hidden);assert(calls.some(c=>c.action==='saveConfig'&&c.p.model==='gpt-6.1-sol'));
 click('[data-action="test-ai"]');assert(calls.some(c=>c.action==='testAi'));assert(calls.some(c=>c.action==='filters'&&c.p.hideSystem===false));
 click('[data-action="back-page"]');search2=doc.querySelector('#search');search2.value='PNC';search2.dispatchEvent(new window.Event('input',{bubbles:true}));click('.app-row');await wait();click('[data-action="apply"]');await wait();assert(calls.some(c=>c.action==='match'));
 // Apply all remains available despite search and hide-system filters. All is a native batch, not a JS loop over visible rows.
 click('[data-action="close"]');click('[data-page="apps"]');const q=doc.querySelector('#search');q.value='PNC';q.dispatchEvent(new window.Event('input',{bubbles:true}));click('[data-action="apply-all"]');await wait();assert(calls.some(c=>c.action==='applyAll'&&!('pkg' in c.p)));assert(doc.querySelector('[data-action="apply-all"]').disabled);assert(doc.querySelector('.batch-title').textContent.includes('0 / 6'));
 model.batch={total:6,applied:4,pending:1,attention:1,skipped:0,running:true,current:'PNC'};send();assert(doc.querySelector('.batch-note').textContent.includes('Working on PNC'));assert(doc.querySelector('.batch-note').textContent.includes('1 need attention'));
 model.batch={total:6,applied:5,pending:0,attention:1,skipped:0,running:false,current:''};send();assert(!doc.querySelector('[data-action="apply-all"]').disabled);assert(doc.querySelector('.batch-note').textContent.includes('See Activity'));
 console.log('PASS: pack availability is not treated as applied; full-library search, alternates, pagination, stale-response rejection and batch dispatch/progress.');
 // App metadata cannot inject markup or attribute event handlers.
 window.IconMatch.receive({type:'catalog',apps:[{pkg:'x.y',label:'<img src=x onerror=alert(1)>',icon:'javascript:alert(1)',pack:false}]});window.IconMatch.back();search3=doc.querySelector('#search');search3.value='';search3.dispatchEvent(new window.Event('input',{bubbles:true}));assert(!doc.querySelector('#appList img'));assert(doc.querySelector('#appList').textContent.includes('<img src=x'));
 console.log('PASS: apps-first navigation, search, remembered filters, real icon rows, preview/apply, collapsed details, icon picker, automatic toggle, import/save, Sol model, dispatch and HTML escaping.');
 console.log('DOM checks verify behavior, not rendered layout or Android service binding.');process.exit(0);
})().catch(e=>{console.error(e);process.exit(1)});
