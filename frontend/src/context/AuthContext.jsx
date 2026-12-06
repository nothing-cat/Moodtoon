import {createContext,useContext,useEffect,useState} from 'react'
import * as authApi from '../services/authApi.js'
import {fetchCurrentUser, updateNickname} from '../services/userApi.js'
const AuthContext=createContext(null)
// 로그인 상태는 서버 세션을 기준으로 하고 이 Provider를 통해 화면에 전달합니다.
export function AuthProvider({children}){
 const [currentUser,setCurrentUser]=useState(null)
 const [isLoading,setLoading]=useState(true)
 useEffect(()=>{let active=true;fetchCurrentUser().then(u=>{if(active)setCurrentUser(u)}).catch(()=>{}).finally(()=>{if(active)setLoading(false)});return()=>{active=false}},[])
 useEffect(() => {
   if (!currentUser) return
   let active = true
   function refreshUser() {
     fetchCurrentUser().then(user => {
       if (!active) return
       setCurrentUser(current => {
         if (current !== currentUser) return current
         return user?.blocked === current.blocked && user?.blockedUntil === current.blockedUntil
           ? current : user
       })
     }).catch(() => {})
   }

   // 다른 탭에서 차단을 변경하거나 기간이 만료되면 계정 상태를 다시 확인합니다.
   window.addEventListener('focus', refreshUser)
   const delay = currentUser.blockedUntil ? Date.parse(currentUser.blockedUntil) - Date.now() : 0
   const timer = currentUser.blocked && currentUser.blockedUntil
     ? setTimeout(refreshUser, Math.max(0, delay) + 1000) : undefined
   return () => {
     active = false
     clearTimeout(timer)
     window.removeEventListener('focus', refreshUser)
   }
 }, [currentUser])
 const login=async form=>{try{await authApi.login(form);setCurrentUser(await fetchCurrentUser());return {ok:true}}catch(e){return {ok:false,message:e.message}}}
 const saveNickname=async nickname=>{
   const user=await updateNickname(nickname)
   setCurrentUser(current=>current?.id===user.id ? user : current)
 }
 const signup=async form=>{try{await authApi.signup(form);return {ok:true}}catch(e){return {ok:false,message:e.message}}}
 const logout=async()=>{await authApi.logout();setCurrentUser(null)}
 const changePassword = async form => {
   await authApi.changePassword(form)
   setCurrentUser(null)
 }
 return <AuthContext.Provider value={{currentUser,isLoading,login,signup,logout,saveNickname,changePassword}}>{children}</AuthContext.Provider>
}
export const useAuth=()=>useContext(AuthContext)
