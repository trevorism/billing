import axios from 'axios'

export async function lookupPayoutAddress(externalId, provider) {
  const { data } = await axios.get('/api/payout-address', { params: { externalId, provider } })
  return data
}

export async function registerPayoutAddress(registration) {
  const { data } = await axios.post('/api/payout-address', registration)
  return data
}

export function reasonFor(error) {
  return error?.response?.data?.message || error?.message || String(error)
}

export function isNotRegistered(error) {
  return error?.response?.status === 400
}
