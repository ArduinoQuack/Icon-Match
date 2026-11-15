const fs=require('fs'),vm=require('vm'),assert=require('assert');
const {parseHTML}=require(process.env.ICONMATCH_DOM_MODULE||'linkedom');
const html=fs.readFileSync(process.argv[2],'utf8'),fixture=JSON.parse(fs.readFileSync(process.argv[3],'utf8'));
const {window}=parseHTML(html),doc=window.document,calls=[];window.setInterval=()=>0;window.scrollTo=()=>{};window.console=console;
window.Native={request(action,raw){calls.push({action,p:JSON.parse(raw)});}};
vm.runInContext(doc.querySelector('script').textContent,vm.createContext(window));
let model=structuredClone(fixture.state);const receive=v=>window.IconMatch.receive(structuredClone(v)),state=()=>receive({type:'state',...model}),last=a=>calls.filter(c=>c.action===a).at(-1);
const ack=c=>receive({type:'ack',request:c.p._request,action:c.action,ok:true});
const click=s=>{const el=doc.querySelector(s);assert(el,'Missing '+s);assert(!el.disabled,'Disabled '+s);el.click();};
const pkg='com.pnc.ecommerce.mobile';
// Catalog pages cannot flash an empty/partial list or replace current apps until completion.
receive({type:'catalog',apps:fixture.apps});state();const old=doc.querySelector('[data-app="'+pkg+'"]');
receive({type:'catalogBegin',token:10});receive({type:'catalogPage',token:10,apps:fixture.apps.slice(0,2)});assert.strictEqual(doc.querySelector('[data-app="'+pkg+'"]'),old);
receive({type:'catalogPage',token:10,apps:fixture.apps.slice(2)});receive({type:'catalogEnd',token:10});assert.strictEqual(doc.querySelector('[data-app="'+pkg+'"]'),old);
model.items[pkg]={status:'apply_error',error:'Short error',updated:1};state();assert.strictEqual(doc.querySelector('[data-app="'+pkg+'"]'),old,'Status update replaced row');
click('[data-app="'+pkg+'"]');receive({type:'detail',pkg,updated:1,error:'Full error',detail:'Long native trace',preview:fixture.state.pncPreview});
const details=doc.querySelector('details[data-details]');details.setAttribute('open','');doc.querySelector('#sheetBody').scrollTop=77;doc.querySelector('pre').scrollTop=33;
receive({type:'detail',pkg,updated:2,error:'New full error',detail:'New native trace',preview:fixture.state.pncPreview});assert.strictEqual(doc.querySelector('details[data-details]'),details);assert(details.hasAttribute('open'));assert.equal(doc.querySelector('#sheetBody').scrollTop,77);assert.equal(doc.querySelector('pre').scrollTop,33);
click('[data-action="apply"]');const match=last('match'),count=calls.filter(c=>c.action==='match').length;assert(doc.querySelector('[data-action="apply"]').disabled);doc.querySelector('[data-action="apply"]').click();assert.equal(calls.filter(c=>c.action==='match').length,count,'Duplicate Apply queued');
receive({type:'toast',message:'Unrelated save finished',close:true});assert(!doc.querySelector('#overlay').hidden,'Unrelated toast closed app sheet');assert(doc.querySelector('[data-action="apply"]').disabled,'Toast cleared action busy state');
model.items[pkg]={status:'queued',error:'',updated:3};state();ack(match);assert(details.isConnected&&details.hasAttribute('open'),'Progress closed Details');assert(doc.querySelector('[data-action="apply"]').disabled);
model.items[pkg]={status:'apply_error',error:'Failed again',updated:4};state();receive({type:'detail',pkg,updated:4,error:'Full latest failure',detail:'Latest stack'});
// Old config completion must not close an app that was opened later.
click('[data-action="close"]');click('[data-action="settings"]');click('[data-action="config"]');doc.querySelector('#apiKey').value='test-only';click('[data-action="save-config"]');const save=last('saveConfig');
click('[data-action="close"]');click('[data-action="back-page"]');click('[data-app="'+pkg+'"]');ack(save);assert(!doc.querySelector('#overlay').hidden);assert.equal(doc.querySelector('#sheetTitle').textContent,'PNC');
// Returning from a long icon gallery restores the app's scroll/header, not the gallery's position.
doc.querySelector('#sheetBody').scrollTop=80;click('[data-action="more"]');click('[data-action="choose"]');const request=last('references');receive({type:'references',token:request.p.token,query:'',offset:0,next:1,total:1,icons:[{id:'uninstalled_alt',label:'Uninstalled Alt',category:'Alternate',icon:fixture.apps[1].icon}]});
doc.querySelector('#sheetBody').scrollTop=250;click('[data-reference="uninstalled_alt"]');assert(doc.querySelector('#sheetHead .app-icon'),'Picker return lost app icon');assert.equal(doc.querySelector('#sheetBody').scrollTop,80);
// Saved UI state restores the selected app and pinned Details after Activity recreation.
receive({type:'restoreUi',value:{page:'apps',query:'PNC',selected:pkg,sheet:'app',more:true,detailsOpen:[[pkg,true]],sheetScroll:91,codeScroll:12,mainScroll:0}});assert.equal(doc.querySelector('#sheetTitle').textContent,'PNC');assert.equal(doc.querySelector('#search').value,'PNC');assert(doc.querySelector('details').hasAttribute('open'));assert.equal(doc.querySelector('#sheetBody').scrollTop,91);
console.log('PASS: atomic catalog loading, stable rows and Details, immediate/duplicate Apply protection, unrelated-toast isolation, late-save isolation, picker header/scroll and restored app state.');
process.exit(0);
