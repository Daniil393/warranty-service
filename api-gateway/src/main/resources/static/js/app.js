document.addEventListener('DOMContentLoaded', () => {
    const main=document.querySelector('main');
    if(main) main.id='workspace';
    const root=document.documentElement;
    const theme=document.querySelector('.theme-toggle');
    function syncTheme(){
        const light=root.dataset.theme==='light';
        const label=light?'Включить тёмную тему':'Включить светлую тему';
        if(theme){
            theme.setAttribute('aria-label',label);
            theme.title=label;
        }
        document.querySelector('meta[name=theme-color]').content=getComputedStyle(document.body).getPropertyValue('--paper').trim();
    }
    syncTheme();
    if(theme) theme.onclick=()=>{
        root.dataset.theme=root.dataset.theme==='light'?'dark':'light';
        try { localStorage.setItem('ws-theme',root.dataset.theme); } catch {}
        syncTheme();
    };
    window.addEventListener('pageshow',()=>{
        try {root.dataset.theme=localStorage.getItem('ws-theme')==='light'?'light':'dark'} catch {}
        syncTheme();
    });
    const path=location.pathname;
    const current=[...document.querySelectorAll('.nav a')].find(a=>a.pathname+a.search===path+location.search)
        || [...document.querySelectorAll('.nav a')].find(a=>!a.search&&(a.pathname===path||path.startsWith(a.pathname+'/')));
    current?.setAttribute('aria-current','page');
    const section=[...document.querySelectorAll('.shortcuts a')].find(a=>a.pathname===path||path.startsWith(a.pathname+'/'));
    if(section)section.setAttribute('aria-current','page');
    else document.querySelector('[popovertarget=sections]')?.classList.add('current');
    document.addEventListener('keydown',e=>{
        if(e.target.closest('input,textarea,select,[contenteditable]')||document.querySelector('dialog[open]'))return;
        if((e.key==='/'&&!e.ctrlKey&&!e.metaKey)||((e.ctrlKey||e.metaKey)&&e.code==='KeyK')){
            const dialog=document.querySelector('#search-dialog');
            if(dialog){e.preventDefault();dialog.showModal()}
        }
    });
    document.querySelectorAll('[data-queue]').forEach(button=>button.onclick=()=>{
        for(const tab of document.querySelectorAll('[data-queue]')){
            tab.setAttribute('aria-pressed',String(tab===button));
            document.getElementById(tab.dataset.queue).hidden=tab!==button;
        }
    });
    // Prefer a neutral package over an unrelated product illustration.
    const models=[/WH-1000/i,/iphone/i,
        /macbook/i,/dualsense/i,
        /canon eos/i,/apple watch/i,/airpods/i,/jbl flip/i];
    for(const thumb of document.querySelectorAll('[data-product]')){
        const name=thumb.dataset.product;
        const index=models.findIndex(pattern=>pattern.test(name));
        if(index!==-1)thumb.classList.add('art-'+index,'pictured');
        else {
            const symbol=/смартфон|galaxy [asz]|redmi|pixel [0-9]/i.test(name)?'smartphone':
                /thinkpad|ноутбук|ideapad|vivobook|aspire/i.test(name)?'laptop':
                /наушник|headphones/i.test(name)?'headphones':/фотокамер|nikon/i.test(name)?'camera':
                /стирал|bosch wa|lg f\d/i.test(name)?'washing-machine':
                /телевизор|smart tv|samsung ue/i.test(name)?'tv':/принтер|laserjet/i.test(name)?'printer':
                /монитор/i.test(name)?'monitor':'package';
            thumb.querySelector('use').setAttribute('href','#icon-'+symbol);
        }
    }
    // Декоративные полосы талона зависят от короткого номера заявки.
    for(const code of document.querySelectorAll('.slip-id .barcode')){
        const digits=code.closest('.slip-id').querySelector('a').textContent.slice(1);
        let x=0;
        const stripes=[];
        for(const digit of digits){
            const value=parseInt(digit,16);
            const end=x+1+(value%4);
            stripes.push('currentColor '+x+'px '+end+'px');
            x=end+1+Math.floor(value/4);
            stripes.push('transparent '+end+'px '+x+'px');
        }
        code.style.backgroundImage='repeating-linear-gradient(90deg,'+stripes.join(',')+')';
    }
    function toast(message,error=false){
        document.querySelector('.toast')?.remove();
        const t=document.createElement('div');
        t.className='toast'+(error?' error':'');
        t.setAttribute('role',error?'alert':'status');
        t.textContent=message;
        const close=document.createElement('button');
        close.textContent='×'; close.setAttribute('aria-label','Закрыть');
        close.onclick=()=>t.remove();t.append(close);document.body.append(t);
        setTimeout(()=>t.remove(),5500);
    }
    document.querySelectorAll('[data-toast]').forEach(el=>toast(el.dataset.toast,el.hasAttribute('data-error')));
    document.querySelectorAll('[data-open]').forEach(btn=>btn.onclick=()=>document.getElementById(btn.dataset.open).showModal());
    document.querySelectorAll('[data-copy]').forEach(btn=>btn.onclick=async()=>{
        btn.closest('[popover]')?.hidePopover();
        try{await navigator.clipboard.writeText(btn.dataset.copy);toast('Номер заявки скопирован')}
        catch{window.prompt('Номер заявки',btn.dataset.copy)}
    });
    document.querySelectorAll('[data-context]').forEach(btn=>{
        const menu=btn.nextElementSibling;
        btn.setAttribute('aria-expanded','false');
        menu.addEventListener('toggle',()=>btn.setAttribute('aria-expanded',String(menu.matches(':popover-open'))));
        btn.onclick=()=>{
            menu.togglePopover();
            if(!menu.matches(':popover-open'))return;
            const r=btn.getBoundingClientRect();
            menu.style.left=Math.max(8,r.right-menu.offsetWidth)+'px';
            menu.style.top=(r.bottom+menu.offsetHeight+10>innerHeight?r.top-menu.offsetHeight:r.bottom)+'px';
            menu.querySelector('a,button')?.focus();
        };
    });
    document.querySelectorAll('[data-confirm]').forEach(btn=>btn.addEventListener('click',e=>{
        e.preventDefault();
        const modal=document.createElement('dialog');
        modal.innerHTML='<form method="dialog"><h2>Подтверждение</h2><p></p><div class="inline"><button class="btn btn-secondary" autofocus>Отмена</button><button class="btn btn-danger" value="yes">Подтвердить</button></div></form>';
        modal.querySelector('p').textContent=btn.dataset.confirm;
        modal.onclose=()=>{
            modal.remove();btn.focus();
            if(modal.returnValue==='yes')btn.form.requestSubmit(btn);
        };
        document.body.append(modal);modal.showModal();
    }));
    document.querySelectorAll('input[type=file]').forEach(input=>{
        const drop=document.createElement('div');
        drop.className='drop';
        drop.innerHTML='<svg><use href="#icon-upload"/></svg><span></span>';
        input.before(drop);drop.append(input);
        const update=()=>{
            const file=input.files[0];
            drop.querySelector('span').textContent=file?file.name:'Перетащите файл или выберите на устройстве';
            input.setCustomValidity(file?.size>5242880?'Размер файла не должен превышать 5 МБ':file&&!/\.(pdf|jpe?g|png)$/i.test(file.name)?'Выберите JPG, PNG или PDF':'');
            if(input.validationMessage&&file)input.reportValidity();
        };
        input.addEventListener('change',update);
        input.ondragover=()=>drop.classList.add('drag');
        input.ondragleave=input.ondrop=()=>drop.classList.remove('drag');
        update();
    });
    document.querySelectorAll('input,textarea,select').forEach(input=>{
        const field=input.closest('.field');
        if(!field)return;
        input.addEventListener('invalid',()=>{
            let msg=field.querySelector('.client-error');
            if(!msg){
                msg=document.createElement('span');msg.className='field-error client-error';
                msg.setAttribute('role','alert');field.append(msg);
            }
            msg.textContent=input.validity.valueMissing?'Заполните поле':input.validity.typeMismatch?'Проверьте формат значения':input.validity.patternMismatch?input.title||'Проверьте формат значения':input.validity.customError?input.validationMessage:'Проверьте значение и допустимый диапазон';
            input.setAttribute('aria-invalid','true');
        });
        input.addEventListener('input',()=>{field.querySelector('.client-error')?.remove();input.removeAttribute('aria-invalid')});
    });
    let pending;
    const wait=()=>{
        if(!main)return;
        pending=setTimeout(()=>{document.documentElement.classList.add('loading');main?.setAttribute('aria-busy','true')},350);
    };
    document.addEventListener('click',e=>{
        const a=e.target.closest('a[href]');
        if(a&&!e.defaultPrevented&&e.button===0&&!e.metaKey&&!e.ctrlKey&&!e.shiftKey&&!a.target&&a.origin===location.origin&&!a.hash&&!a.download&&!/download|export|print/.test(a.pathname))wait();
    });
    document.addEventListener('submit',e=>{
        if(e.defaultPrevented||e.target.method==='dialog'||e.target.target||/export|download/.test(e.target.action))return;
        if(e.target.dataset.pending){e.preventDefault();return}
        e.target.dataset.pending='true';wait();
    });
    window.addEventListener('pageshow',()=>{
        clearTimeout(pending);document.documentElement.classList.remove('loading');main?.removeAttribute('aria-busy');
        document.querySelectorAll('form[data-pending]').forEach(form=>delete form.dataset.pending);
    });
    document.querySelectorAll('input[type=password]').forEach(input => {
        if (!input.parentElement.classList.contains('input-wrap')) {
            const wrapper = document.createElement('div');
            wrapper.className = 'input-wrap';
            input.before(wrapper);
            wrapper.append(input);
        }
        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'password-toggle';
        button.setAttribute('aria-controls', input.id);
        button.setAttribute('aria-pressed', 'false');
        button.setAttribute('aria-label', 'Показать пароль');
        button.innerHTML = '<svg aria-hidden="true"><use href="#icon-eye"/></svg>';
        button.addEventListener('click', () => {
            const show = input.type === 'password';
            input.type = show ? 'text' : 'password';
            button.setAttribute('aria-pressed', String(show));
            button.setAttribute('aria-label', show ? 'Скрыть пароль' : 'Показать пароль');
        });
        input.after(button);
    });

    document.querySelectorAll('[data-login]').forEach(button => {
        button.addEventListener('click', () => {
            document.querySelector('#username').value = button.dataset.login;
            const password = document.querySelector('#password');
            password.type = 'password';
            const toggle = password.nextElementSibling;
            toggle.setAttribute('aria-pressed', 'false');
            toggle.setAttribute('aria-label', 'Показать пароль');
            password.value = document.querySelector('.demo-box strong').textContent;
            button.closest('details').open = false;
            document.querySelector('.login-form button[type=submit]').focus();
        });
    });

    const confirmPassword = document.querySelector('#passwordConfirmation');
    if (confirmPassword) {
        const password = document.querySelector('#password');
        const validate = () => confirmPassword.setCustomValidity(
            confirmPassword.value && password.value !== confirmPassword.value ? 'Пароли не совпадают' : '');
        [password, confirmPassword].forEach(el => el.addEventListener('input', validate));
    }

    document.querySelectorAll('input[type=tel]').forEach(phone => {
        phone.addEventListener('focus', () => { if (!phone.value) phone.value = '+7 '; });
        phone.addEventListener('blur', () => { if (phone.value.trim() === '+7') phone.value = ''; });
        phone.addEventListener('input', event => {
            const value = phone.value;
            if (event.isComposing || event.inputType?.startsWith('delete') ||
                    phone.selectionStart !== value.length || !/^\+7[ 0-9()-]*$/.test(value)) return;
            const digits = value.slice(2).replace(/\D/g, '');
            if (!digits || digits.length > 10) return;
            const groups = digits.match(/^(\d{1,3})(\d{0,3})(\d{0,2})(\d{0,2})$/);
            phone.value = '+7 (' + groups[1] + (groups[2] ? ') ' + groups[2] : '') +
                (groups[3] ? '-' + groups[3] : '') + (groups[4] ? '-' + groups[4] : '');
        });
        phone.addEventListener('paste', event => {
            const value = event.clipboardData?.getData('text').trim();
            if (!value) return;
            if (value.length > phone.maxLength) {
                event.preventDefault();
                phone.setCustomValidity(phone.title);
                phone.reportValidity();
                return;
            }
            if (value.startsWith('+')) phone.select();
        });
        phone.addEventListener('input', () => phone.setCustomValidity(''));
    });

    let pageSize=10;
    try{pageSize=Number(localStorage.getItem('ws-page-size'))||10}catch{}
    if(![10,20,50].includes(pageSize))pageSize=10;
    const sizeInput=document.querySelector('#pageSize');
    if(sizeInput){
        sizeInput.value=String(pageSize);
        sizeInput.onchange=()=>{try{localStorage.setItem('ws-page-size',sizeInput.value);toast('Настройка сохранена')}catch{toast('Браузер запретил сохранение',true)}};
    }
    const role=document.querySelector('#role');
    if(role){
        const update=()=>document.querySelectorAll('[data-role-field]').forEach(field=>{
            field.hidden=field.dataset.roleField!==role.value;
            field.querySelector('select').disabled=field.hidden;
            field.querySelector('select').required=!field.hidden;
        });
        role.addEventListener('change',update);update();
    }
    const product=document.querySelector('#productId');
    const device=document.querySelector('#new-device');
    if(device&&product){
        const update=()=>{
            device.hidden=device.disabled=!!product.value;
            document.querySelector('[name="receipt"]').required=!product.value;
        };
        product.addEventListener('change',update);update();
    }
    document.querySelectorAll('[data-print]').forEach(b=>b.onclick=()=>window.print());
    document.querySelectorAll('.table-wrap table').forEach(table=>{
        const heads=[...table.querySelectorAll('thead th')];
        if(!heads.length||!table.tBodies.length)return;
        const body=table.tBodies[0],wrap=table.parentElement;
        const rows=[...body.rows];
        rows.forEach(row=>{
            [...row.cells].forEach((cell,j)=>{
                const label=heads[j]?.textContent.trim();
                if(label)cell.dataset.label=label;
            });
            const link=row.querySelector('a.cell-main');
            if(!link)return;
            row.dataset.link=link.href;
            row.onclick=e=>{
                if(e.target.closest('a,button,form,input,select,[popover]')||window.getSelection()?.toString())return;
                link.click();
            };
        });
        wrap.classList.add('responsive-table');
        if(rows.length<2)return;
        let page=0,sortBy=-1,order=1;
        const size=pageSize;
        let filter='';
        const localFilter=!table.closest('.desk')&&!document.querySelector('main form input[type=search],main form input[name=query]')&&!table.classList.contains('claim-table');
        if(localFilter){
            const tools=document.createElement('label');
            tools.className='table-search';
            tools.innerHTML='<span>Поиск в таблице</span><input type="search" placeholder="Введите часть названия или номера">';
            wrap.before(tools);
            tools.querySelector('input').oninput=e=>{
                filter=e.target.value.trim().toLocaleLowerCase('ru');page=0;draw();
            };
        }
        const pager=document.createElement('nav');
        pager.className='pagination';pager.setAttribute('aria-label','Страницы таблицы');
        if(localFilter||rows.length>size)wrap.after(pager);
        const mobile=document.createElement('div');
        mobile.className='mobile-sort';
        mobile.innerHTML='<select aria-label="Сортировка"><option value="">Сортировка</option></select>';
        const choice=mobile.firstChild;
        const controls=table.closest('.claims')?.querySelector('.claim-controls');
        if(controls){
            controls.querySelector('form').after(mobile);
            mobile.title='Сортировка';
            mobile.insertAdjacentHTML('beforeend','<svg aria-hidden="true"><use href="#icon-arrow-down-up"/></svg>');
        }else wrap.before(mobile);
        const collator=new Intl.Collator('ru',{numeric:true});
        const draw=()=>{
            const matches=filter?rows.filter(row=>[...row.cells].some(cell=>cell.textContent.toLocaleLowerCase('ru').includes(filter))):rows;
            const pages=Math.ceil(matches.length/size);
            const visible=new Set(matches.slice(page*size,(page+1)*size));
            rows.forEach(row=>row.hidden=!visible.has(row));
            pager.replaceChildren();
            const count=document.createElement('span');count.setAttribute('aria-live','polite');
            count.textContent=matches.length?(page*size+1)+'–'+Math.min(matches.length,(page+1)*size)+' из '+matches.length:'Совпадений нет. Измените запрос.';
            pager.append(count);
            if(pages<2)return;
            const add=(name,index,label)=>{
                const b=document.createElement('button');b.type='button';b.textContent=name;
                b.setAttribute('aria-label',label);b.disabled=index<0||index>=pages;
                if(page===index)b.setAttribute('aria-current','page');
                b.onclick=()=>{page=index;draw();wrap.scrollIntoView({block:'start'});pager.querySelector('[aria-current]').focus({preventScroll:true})};
                pager.append(b);
            };
            add('‹',page-1,'Предыдущая страница');
            for(let j=0;j<pages;j++)if(Math.abs(j-page)<=1||j===0||j===pages-1)add(j+1,j,'Страница '+(j+1));
            add('›',page+1,'Следующая страница');
        };
        const key=(row,k)=>{
            const cell=row.cells[k];
            const value=cell?.dataset.sort||cell?.innerText?.trim()||cell?.textContent.trim()||'';
            return value.replace(/^(\d\d)\.(\d\d)\.(\d{4})/,'$3-$2-$1');
        };
        const sort=(k,dir)=>{
            sortBy=k;order=dir;page=0;
            const keys=new Map(rows.map(row=>[row,key(row,k)]));
            rows.sort((a,b)=>order*collator.compare(keys.get(a),keys.get(b)));
            body.append(...rows);
            heads.forEach(h=>h.removeAttribute('aria-sort'));
            heads[k].setAttribute('aria-sort',dir===1?'ascending':'descending');
            choice.value=k+':'+dir;draw();
        };
        choice.onchange=()=>{if(choice.value)sort(...choice.value.split(':').map(Number))};
        heads.forEach((th,k)=>{
            const title=th.textContent.trim();
            if(!title||th.children.length)return;
            const b=document.createElement('button');b.type='button';b.className='sort';b.textContent=title;
            b.insertAdjacentHTML('beforeend','<svg aria-hidden="true"><use href="#icon-arrow-down-up"/></svg>');
            b.onclick=()=>sort(k,sortBy===k?-order:1);th.replaceChildren(b);
            choice.add(new Option(title+' ↑',k+':1'));choice.add(new Option(title+' ↓',k+':-1'));
        });
        draw();
    });
    const layouts=document.querySelector('.layouts');
    const claimTable=document.querySelector('.claims .claim-table');
    if(layouts&&claimTable){
        const registry=claimTable.closest('.registry');
        const wrap=claimTable.parentElement;
        const board=document.createElement('div');
        board.className='claim-board';
        wrap.after(board);
        const byStage=new Map();
        for(const option of document.querySelectorAll('#status option')){
            if(option.value)byStage.set(option.value,[]);
        }
        for(const row of claimTable.tBodies[0].rows){
            const key=row.dataset.state;
            if(!byStage.has(key))byStage.set(key,[]);
            byStage.get(key).push(row);
        }
        for(const rows of byStage.values()){
            if(!rows.length)continue;
            const column=document.createElement('section');
            const title=document.createElement('h2');
            const badge=rows[0].querySelector('.badge');
            title.className='board-heading '+badge.classList[1];
            title.textContent=badge.textContent+' · '+rows.length;
            column.append(title);
            for(const row of rows){
                const card=document.createElement('a');
                card.href=row.dataset.link;
                const text=document.createElement('span');
                text.textContent=row.querySelector('.slip-model .cell-main').textContent;
                const meta=document.createElement('small');
                meta.textContent=row.querySelector('.slip-id a').textContent+' · '+row.querySelector('.slip-due .nowrap').textContent.trim();
                text.append(meta);
                card.append(row.querySelector('.product-art').cloneNode(true),text);
                column.append(card);
            }
            board.append(column);
        }
        function changeLayout(mode){
            if(!['tickets','table','board'].includes(mode))mode='tickets';
            registry.parentElement.querySelector('.brief:not([hidden]) button')?.click();
            wrap.classList.toggle('tickets',mode==='tickets');
            wrap.hidden=mode==='board';
            board.hidden=mode!=='board';
            registry.querySelectorAll('.pagination,.mobile-sort').forEach(el=>el.hidden=mode==='board');
            for(const b of layouts.children)b.setAttribute('aria-pressed',String(mode===b.dataset.layout));
        }
        let mode='tickets';
        try { mode=localStorage.getItem('ws-claims-layout')||mode } catch {}
        changeLayout(mode);
        layouts.hidden=false;
        for(const button of layouts.children)button.onclick=()=>{
            changeLayout(button.dataset.layout);
            try {localStorage.setItem('ws-claims-layout',button.dataset.layout)} catch {}
            button.focus({preventScroll:true});
        };
    }

    // Сводка использует уже загруженные строки с теми же ограничениями доступа.
    const registry=document.querySelector('.registry:has(.peek)');
    if(registry){
        const panel=document.createElement('aside');
        panel.className='brief';
        panel.setAttribute('aria-label','Сводка по заявке');
        panel.innerHTML='<header><span class="mono"></span><button aria-label="Закрыть сводку" class="icon-button"><svg><use href="#icon-x"/></svg></button></header>'+
            '<h2></h2><small class="mono"></small><p class="brief-state"></p><dl><dt>Клиент</dt><dd></dd><dt>Неисправность</dt><dd></dd><dd></dd><dt>Гарантия</dt><dd></dd></dl>'+
            '<a class="btn btn-primary">Открыть заявку</a><a class="btn btn-secondary">Документы</a>';
        panel.hidden=true;
        const split=document.createElement('div');
        split.className='inspection';
        registry.before(split);split.append(registry,panel);
        let last;
        const close=(focus=true)=>{
            panel.hidden=true;
            document.querySelectorAll('[data-brief-inert]').forEach(el=>{
                el.inert=false;delete el.dataset.briefInert;
            });
            panel.removeAttribute('role');panel.removeAttribute('aria-modal');
            if(last){
                last.setAttribute('aria-expanded','false');
                last.closest('tr').classList.remove('inspected');
                if(focus)last.focus();
            }
        };
        panel.querySelector('button').onclick=()=>close();
        const narrow=matchMedia('(max-width:1199px)');
        narrow.addEventListener('change',()=>{if(!panel.hidden)close(panel.contains(document.activeElement))});
        panel.onkeydown=e=>{
            if(e.key==='Escape')close();
            if(narrow.matches&&e.key==='Tab'){
                const first=panel.querySelector('button'),end=panel.lastElementChild;
                if(e.shiftKey&&document.activeElement===first){e.preventDefault();end.focus()}
                else if(!e.shiftKey&&document.activeElement===end){e.preventDefault();first.focus()}
            }
        };
        const inspect=(button,manual)=>{
            close(false);
            const row=button.closest('tr'),link=row.querySelector('a.cell-main');
            const d=button.dataset;
            panel.querySelector('header span').textContent=link.textContent;
            panel.querySelector('h2').textContent=d.device;
            panel.querySelector('small').textContent=d.sn;
            panel.querySelector('p').textContent=d.state;
            panel.querySelectorAll('dd').forEach((el,i)=>el.textContent=[d.customer,d.fault,d.desc,d.warranty||'Нет данных'][i]||'');
            panel.querySelectorAll('a').forEach((el,i)=>el.href=link.href+(i?'#documents':''));
            last=button;
            row.classList.add('inspected');
            button.setAttribute('aria-expanded','true');
            panel.hidden=false;
            if(narrow.matches){
                panel.setAttribute('role','dialog');panel.setAttribute('aria-modal','true');
                for(let child=panel;child!==document.body;child=child.parentElement){
                    for(const sibling of child.parentElement.children){
                        if(sibling!==child && sibling instanceof HTMLElement && !sibling.inert){
                            sibling.dataset.briefInert='';sibling.inert=true;
                        }
                    }
                }
            }
            if(manual){
                panel.querySelector('button').focus({preventScroll:true});
                panel.scrollIntoView({block:'nearest'});
            }
        };
        registry.querySelectorAll('.peek').forEach(btn=>{
            btn.setAttribute('aria-expanded','false');
            btn.title='Краткая сводка';
            btn.onclick=()=>inspect(btn,true);
        });
        registry.addEventListener('click',e=>{if(e.target.closest('.pagination,.sort'))close(false)});
        registry.querySelector('.mobile-sort')?.addEventListener('change',()=>close(false));

    }

    // Переход к последнему событию этапа, включая повторную диагностику.
    const events=[...document.querySelectorAll('[data-event]')];
    document.querySelectorAll('[data-stage]').forEach(step=>{
        const item=events.findLast(entry=>entry.dataset.event===step.dataset.stage);
        if(!item)return;
        const button=document.createElement('button');
        button.type='button';
        button.textContent=step.textContent;
        button.title='Показать в истории';
        button.onclick=()=>{
            item.tabIndex=-1;
            item.focus({preventScroll:true});
            item.scrollIntoView({block:'center'});
        };
        step.replaceChildren(button);
    });
    // Разделы длинных карточек создаются только для доступных действий.
    const sections=[...document.querySelectorAll('.grid-sidebar section.card')].filter(s=>s.querySelector('h2,h3')&&s.getClientRects().length);
    if(sections.length>=3){
        const index=document.createElement('nav');
        index.className='index';
        index.setAttribute('aria-label','Разделы карточки');
        sections.forEach((s,i)=>{
            s.id||='section-'+i;
            const a=document.createElement('a');
            a.href='#'+s.id;
            a.textContent=s.querySelector('h2,h3').textContent;
            index.append(a);
        });
        document.querySelector('.grid-sidebar').before(index);
    }
    const ruleSelect = document.querySelector('[data-warranty-rule]');
    const monthsInput = document.querySelector('[data-warranty-months]');
    if (ruleSelect && monthsInput) {
        ruleSelect.addEventListener('change', () => {
            const option = ruleSelect.options[ruleSelect.selectedIndex];
            if (option && option.dataset.months) {
                monthsInput.value = option.dataset.months;
            }
        });
    }

    const status = document.querySelector('[data-live-claim]');
    if (status) {
        const claimId = status.dataset.liveClaim;
        let currentStatus = status.dataset.status;
        window.setInterval(async () => {
            try {
                const response = await fetch(`/api/public/claims/${claimId}/status`, {headers: {'Accept': 'application/json'}});
                if (!response.ok) return;
                const data = await response.json();
                if (data.status !== currentStatus) {
                    window.location.reload();
                }
            } catch (_) {
                status.dataset.stale = 'true';
            }
        }, 20000);
    }
});
