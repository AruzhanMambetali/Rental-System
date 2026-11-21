import {createContext,useContext,useState,useEffect,useRef,useCallback} from 'react'
import {api,getToken,setToken} from './api.js'
const Ctx=createContext();export const useApp=()=>useContext(Ctx)
export const ST={available:['В наличии','green'],booked:['Забронировано','gold'],rented:['В аренде','blue'],sold:['Продано','blue'],cleaning:['На чистке','gray'],pending:['Ожидает','gold'],confirmed:['Подтверждена','green'],cancelled:['Отменена','gray']}
export const NEXT={available:'booked',booked:'rented',rented:'cleaning',cleaning:'available'}
export const CLEAN=2,PREPAY=0.3
export const codeOf=i=>'KU-'+i.article
export const money=n=>n.toLocaleString('ru-RU')+' ₸'
export const iso=d=>d.toISOString().slice(0,10)
export const add=(s,n)=>{const d=new Date(s);d.setUTCDate(d.getUTCDate()+n);return iso(d)}
export const days=(a,b)=>Math.round((new Date(b)-new Date(a))/864e5)+1
const KEY='ku1:'
// В localStorage остаются только настройки браузера: язык и избранное. Всё остальное — в базе данных на сервере
function usePersist(k,init){const [v,setV]=useState(()=>{try{const s=localStorage.getItem(KEY+k);return s?JSON.parse(s):init}catch{return init}})
 useEffect(()=>{try{localStorage.setItem(KEY+k,JSON.stringify(v))}catch{}},[k,v]);return[v,setV]}
const isStaff=u=>u&&(u.role==='manager'||u.role==='owner')

export function AppProvider({children}){
 const [items,setItems]=useState([]),[orders,setOrders]=useState([]),[users,setUsers]=useState([]),[busy,setBusy]=useState([]),[notifs,setNotifs]=useState([])
 const [user,setUserState]=useState(null),[ready,setReady]=useState(false),[error,setError]=useState('')
 const [favs,setFavs]=usePersist('favs',[]),[lang,setLang]=usePersist('lang','ru')
 const userRef=useRef(null),setUser=u=>{userRef.current=u;setUserState(u)}

 // Загрузить данные с сервера: каталог и занятые даты — всем, заказы и пользователи — после входа
 const refresh=useCallback(async(u=userRef.current)=>{
  const [it,b,o,us,nt]=await Promise.all([api('/items'),api('/orders/busy'),u?api('/orders'):[],isStaff(u)?api('/users'):u?[u]:[],u?api('/notifications'):[]])
  setItems(it);setBusy(b);setOrders(o);setUsers(us);setNotifs(nt);setError('')},[])

 useEffect(()=>{let alive=true
  ;(async()=>{let u=null
   if(getToken()){try{u=await api('/auth/me')}catch(e){if(e.status===401)setToken(null);else throw e}}
   setUser(u);await refresh(u)})().catch(e=>alive&&setError(e.message)).finally(()=>alive&&setReady(true))
  // обновляем данные каждые 15 секунд и при возврате на вкладку — менеджер сразу видит новые заказы
  const tick=()=>refresh().catch(e=>setError(e.message)),t=setInterval(tick,15000)
  window.addEventListener('focus',tick);return()=>{alive=false;clearInterval(t);window.removeEventListener('focus',tick)}},[refresh])

 // Обёртка для действий сотрудников: запрос → обновить данные; ошибку показать
 const act=fn=>async(...a)=>{try{const r=await fn(...a);await refresh();return r}catch(e){if(e.status===401)logout();window.alert(e.message);await refresh().catch(()=>{})}}

 // Проверка дат на сайте (подсказка в календаре). Окончательно даты проверяет сервер
 const live=busy
 const conflict=(id,a,b)=>live.some(o=>o.itemId===id&&a<=add(o.to,CLEAN)&&add(b,CLEAN)>=o.from)
 const dayState=(id,k)=>{let s=null;for(const o of live){if(o.itemId!==id)continue;if(k>=o.from&&k<=o.to)return'busy';if(k>=add(o.from,-CLEAN)&&k<=add(o.to,CLEAN))s='clean'}return s}
 const nearest=(id,from,n)=>{const r=[],t=iso(new Date());for(let i=-30;i<120&&r.length<2;i++){const a=add(from,i),b=add(a,n-1);if(a>=t&&!conflict(id,a,b)){r.push([a,b]);i+=n}}return r}

 const placeOrder=async o=>{try{await api('/orders',{method:'POST',body:o});await refresh();return{ok:true}}
  catch(e){refresh().catch(()=>{});return e.status===409?{ok:false,slots:e.data?.slots||[]}:{ok:false,msg:e.message}}}
 const setItemStatus=act((id,status)=>api(`/items/${id}/status`,{method:'PATCH',body:{status}}))
 const setOrderStatus=act((id,status)=>api(`/orders/${id}/status`,{method:'PATCH',body:{status}}))
 const markPaid=act(id=>api(`/orders/${id}/paid`,{method:'PATCH',body:{paid:true}}))
 const addItem=act(f=>api('/items',{method:'POST',body:f}))
 const updateItem=act((id,f)=>api(`/items/${id}`,{method:'PATCH',body:f}))
 const deleteItem=act(async id=>{await api(`/items/${id}`,{method:'DELETE'});setFavs(f=>f.filter(x=>x!==id))})
 const setUserRole=act((id,role)=>api(`/users/${id}/role`,{method:'PATCH',body:{role}}))

 const enter=async(path,body)=>{try{const r=await api(path,{method:'POST',body});setToken(r.token);setUser(r.user);await refresh(r.user).catch(e=>setError(e.message));return true}catch{return false}}
 const login=(email,password)=>enter('/auth/login',{email,password})
 const register=(name,email,password)=>enter('/auth/register',{name,email,password})
 const logout=()=>{setToken(null);setUser(null);setOrders([]);setUsers([]);setNotifs([])}
 // Уведомления: отметить все прочитанными (на сервере и сразу на экране)
 const readNotifs=async()=>{setNotifs(l=>l.map(n=>({...n,read:true})));try{await api('/notifications/read',{method:'POST'})}catch{}}

 return <Ctx.Provider value={{lang,setLang,dayState,markPaid,updateItem,deleteItem,favs,toggleFav:id=>setFavs(f=>f.includes(id)?f.filter(x=>x!==id):[...f,id]),items,orders,users,user,notifs,readNotifs,conflict,nearest,placeOrder,setOrderStatus,setItemStatus,setUserRole,addItem,login,register,logout,refresh}}>
  {error&&<div className="wrap" role="alert" style={{margin:'12px auto',padding:'10px 14px',borderRadius:10,background:'#fbe9e9',color:'#8a2b2b'}}>{error} <button className="btn sm out" onClick={()=>refresh().catch(e=>setError(e.message))}>Повторить</button></div>}
  {ready?children:<p className="wrap sec" style={{textAlign:'center'}}>Загрузка…</p>}</Ctx.Provider>}

export const readPhoto=file=>new Promise(res=>{const r=new FileReader();r.onload=()=>{const im=new Image();im.onload=()=>{
 const k=Math.min(1,1100/im.height),c=document.createElement('canvas');c.width=im.width*k;c.height=im.height*k;c.getContext('2d').drawImage(im,0,0,c.width,c.height)
 const s=document.createElement('canvas');s.width=s.height=8;const y=s.getContext('2d');y.drawImage(im,0,0,8,8);const d=y.getImageData(0,0,8,8).data;let R=0,G=0,B=0;for(let i=0;i<d.length;i+=4){R+=d[i];G+=d[i+1];B+=d[i+2]}
 const n=d.length/4,m=v=>Math.round(255-(255-v/n)*.3);res({src:c.toDataURL('image/jpeg',.82),tone:`rgb(${m(R)},${m(G)},${m(B)})`})};im.src=r.result};r.readAsDataURL(file)})
