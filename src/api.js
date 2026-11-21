// Обращения к backend (/api). В режиме разработки Vite проксирует /api на http://localhost:4000
const TOKEN = 'ku1:token'

export const getToken = () => { try { return localStorage.getItem(TOKEN) } catch { return null } }
export const setToken = t => { try { t ? localStorage.setItem(TOKEN, t) : localStorage.removeItem(TOKEN) } catch {} }

export async function api(path, {method = 'GET', body} = {}) {
  const headers = {}
  const token = getToken()
  if (token) headers.Authorization = 'Bearer ' + token
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  let res
  try {
    res = await fetch('/api' + path, {method, headers, body: body !== undefined ? JSON.stringify(body) : undefined})
  } catch {
    const e = new Error('Сервер недоступен. Проверьте, что backend запущен.'); e.status = 0; throw e
  }
  const data = res.status === 204 ? null : await res.json().catch(() => null)
  if (!res.ok) {
    // без JSON-ответа и с кодом 5xx — это прокси Vite/туннель: backend не отвечает
    const e = new Error(data?.error || (res.status >= 500 ? 'Сервер недоступен. Проверьте, что backend запущен.' : `Ошибка ${res.status}`))
    e.status = res.status; e.data = data
    throw e
  }
  return data
}
