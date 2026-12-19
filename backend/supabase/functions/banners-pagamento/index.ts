// Edge Function: banners-pagamento — plano Norte Banners com Pix Asaas e
// ativação automática. Preparada em 18/12/2026, ainda NÃO publicada.
// Secrets necessários no Supabase: ASAAS_API_KEY, ASAAS_ENV (production|sandbox),
// ASAAS_WEBHOOK_TOKEN. Preços configuráveis: BANNERS_PRECO_MENSAL / _ANUAL.
// Ações do app: {action:'create_pix',plano:'mensal'|'anual',device_id}
//               {action:'check',payment_id,device_id}
//               {action:'status',device_id}
// Webhook Asaas (PAYMENT_RECEIVED/CONFIRMED): ativa sozinho pelo
// externalReference = device_id|plano. Venceu sem pagar: premium_until
// fica no passado e o app volta pro grátis sozinho.
import { createClient } from 'https://esm.sh/@supabase/supabase-js@2'

const KEY = Deno.env.get('ASAAS_API_KEY') || ''
const ENV = Deno.env.get('ASAAS_ENV') || 'sandbox'
const WEBHOOK_TOKEN = Deno.env.get('ASAAS_WEBHOOK_TOKEN') || ''
const PRECOS: Record<string, { valor: number; dias: number }> = {
  mensal: { valor: Number(Deno.env.get('BANNERS_PRECO_MENSAL') || '9.90'), dias: 30 },
  anual: { valor: Number(Deno.env.get('BANNERS_PRECO_ANUAL') || '79.90'), dias: 365 },
}
const base = ENV === 'production' ? 'https://api.asaas.com/v3' : 'https://sandbox.asaas.com/api/v3'
const cors = { 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type, asaas-access-token', 'Access-Control-Allow-Methods': 'POST, OPTIONS' }
const json = (o: unknown, s = 200) => new Response(JSON.stringify(o), { status: s, headers: { ...cors, 'Content-Type': 'application/json' } })

async function asaas(path: string, method = 'GET', body?: unknown) {
  const r = await fetch(base + path, { method, headers: { access_token: KEY, 'Content-Type': 'application/json', 'User-Agent': 'NorteBanners' }, body: body ? JSON.stringify(body) : undefined })
  const j = await r.json().catch(() => ({}))
  if (!r.ok) throw new Error(j?.errors?.[0]?.description || ('Asaas HTTP ' + r.status))
  return j
}

Deno.serve(async (req) => {
  if (req.method === 'OPTIONS') return new Response('ok', { headers: cors })
  const admin = createClient(Deno.env.get('SUPABASE_URL')!, Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!)
  const body = await req.json().catch(() => ({})) as Record<string, any>

  async function ativar(deviceId: string, plano: string, paymentId: string) {
    const dias = PRECOS[plano]?.dias || 30
    const { data } = await admin.from('banners_assinaturas').select('premium_until').eq('device_id', deviceId).maybeSingle()
    const baseMs = Math.max(Date.now(), data?.premium_until ? new Date(data.premium_until).getTime() : 0)
    const until = new Date(baseMs + dias * 86400000)
    await admin.from('banners_assinaturas').upsert({ device_id: deviceId, premium_until: until.toISOString(), plano, payment_id: paymentId, updated_at: new Date().toISOString() })
    return until.getTime()
  }
  async function status(deviceId: string) {
    const { data } = await admin.from('banners_assinaturas').select('premium_until').eq('device_id', deviceId).maybeSingle()
    return data?.premium_until ? new Date(data.premium_until).getTime() : 0
  }

  try {
    // Webhook do Asaas
    if (body.event && body.payment) {
      if (WEBHOOK_TOKEN && req.headers.get('asaas-access-token') !== WEBHOOK_TOKEN) return json({ ok: false }, 401)
      if (['PAYMENT_RECEIVED', 'PAYMENT_CONFIRMED'].includes(body.event)) {
        const [deviceId, plano] = String(body.payment.externalReference || '').split('|')
        if (deviceId) await ativar(deviceId, plano || 'mensal', body.payment.id)
      }
      return json({ ok: true })
    }
    if (!KEY) return json({ error: 'pagamento em preparação' }, 503)
    const deviceId = String(body.device_id || '')
    if (!deviceId) return json({ error: 'device_id obrigatório' }, 400)

    if (body.action === 'status') return json({ premium_until: await status(deviceId) })

    if (body.action === 'create_pix') {
      const plano = body.plano === 'anual' ? 'anual' : 'mensal'
      // Cliente genérico reutilizável por aparelho (sem dados pessoais no app).
      const clientes = await asaas(`/customers?externalReference=${encodeURIComponent(deviceId)}`)
      let customer = clientes.data?.[0]?.id
      if (!customer) {
        const c = await asaas('/customers', 'POST', { name: 'Cliente Norte Banners', externalReference: deviceId })
        customer = c.id
      }
      const due = new Date(Date.now() + 86400000).toISOString().slice(0, 10)
      const pay = await asaas('/payments', 'POST', {
        customer, billingType: 'PIX', value: PRECOS[plano].valor, dueDate: due,
        description: `Norte Banners ${plano}`, externalReference: `${deviceId}|${plano}`,
      })
      const qr = await asaas(`/payments/${pay.id}/pixQrCode`)
      return json({ payment_id: pay.id, pix_copia_cola: qr.payload || '' })
    }

    if (body.action === 'check') {
      const pay = await asaas(`/payments/${body.payment_id}`)
      if (['RECEIVED', 'CONFIRMED', 'RECEIVED_IN_CASH'].includes(pay.status)) {
        const plano = String(pay.externalReference || '').split('|')[1] || 'mensal'
        return json({ premium_until: await ativar(deviceId, plano, pay.id) })
      }
      return json({ premium_until: await status(deviceId) })
    }
    return json({ error: 'ação desconhecida' }, 400)
  } catch (e) {
    return json({ error: 'Não consegui processar agora.' }, 500)
  }
})
