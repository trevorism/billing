<script setup>
import { ref, computed, onMounted } from 'vue'
import { fetchNetworks } from '../session'
import { lookupPayoutAddress, registerPayoutAddress, reasonFor, isNotRegistered } from '../payouts'

const networks = ref([])
const externalId = ref('')
const name = ref('')
const provider = ref(null)
const address = ref('')

const busy = ref(false)
const error = ref('')
const registered = ref(null)
const lookedUp = ref('')

const providerOptions = computed(() => networks.value.map((network) => ({ text: network.label, value: network.key })))
const selectedNetwork = computed(() => networks.value.find((network) => network.key === provider.value))
const expectedPrefix = computed(() => {
  if (selectedNetwork.value?.chain !== 'cardano') return ''
  return selectedNetwork.value.walletNetwork === 'mainnet' ? 'addr1' : 'addr_test'
})

onMounted(async () => {
  networks.value = await fetchNetworks()
  provider.value = networks.value[0]?.key ?? null
})

async function look() {
  busy.value = true
  error.value = ''
  registered.value = null
  lookedUp.value = ''
  try {
    registered.value = await lookupPayoutAddress(externalId.value.trim(), provider.value)
    address.value = registered.value.address
  } catch (e) {
    lookedUp.value = isNotRegistered(e)
      ? 'Not registered on that provider yet. Fill in an address below and register it.'
      : ''
    if (!lookedUp.value) {
      error.value = reasonFor(e)
    }
  } finally {
    busy.value = false
  }
}

async function register() {
  busy.value = true
  error.value = ''
  registered.value = null
  lookedUp.value = ''
  try {
    registered.value = await registerPayoutAddress({
      externalId: externalId.value.trim(),
      name: name.value.trim(),
      provider: provider.value,
      address: address.value.trim()
    })
  } catch (e) {
    error.value = reasonFor(e)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <va-card class="panel">
    <va-card-title>Where you get paid</va-card-title>
    <va-card-content>
      <p class="note">
        An attestation names its payee by external identity, and the oracle turns that into an
        address through this registration. One address per provider, and it must be on that
        provider's network — a wrong-network address would fail long after the mistake.
      </p>

      <va-input v-model="externalId" label="External identity" placeholder="github:yourname" />
      <va-input v-model="name" label="Display name" placeholder="shown on the vendor record" />
      <va-select v-model="provider" :options="providerOptions" label="Provider" value-by="value" text-by="text" />
      <va-input v-model="address" label="Payout address"
                :placeholder="expectedPrefix ? `starts with ${expectedPrefix}` : 'where to send the money'" />

      <div class="actions">
        <va-button :loading="busy" :disabled="!externalId.trim() || !provider" @click="look">Look up</va-button>
        <va-button :loading="busy" :disabled="!externalId.trim() || !provider || !address.trim()" @click="register">
          Register
        </va-button>
      </div>

      <va-alert v-if="error" color="danger" border="left" class="problem">{{ error }}</va-alert>
      <va-alert v-if="lookedUp" color="info" border="left" class="problem">{{ lookedUp }}</va-alert>
      <va-alert v-if="registered" color="success" border="left" class="done">
        {{ registered.externalId }} is paid at {{ registered.address }} on {{ registered.provider }}.
      </va-alert>
    </va-card-content>
  </va-card>
</template>

<style scoped>
.panel { max-width: 640px; margin: 2rem auto; }
.panel :deep(.va-input-wrapper), .panel :deep(.va-select) { margin-bottom: 0.75rem; }
.note { margin-bottom: 1rem; }
.actions { display: flex; gap: 0.5rem; margin-top: 0.5rem; }
.problem, .done { margin-top: 0.75rem; word-break: break-all; }
</style>
