import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import PayoutRegistration from '../src/components/PayoutRegistration.vue'
import { fetchNetworks } from '../src/session'
import { lookupPayoutAddress, registerPayoutAddress } from '../src/payouts'

vi.mock('../src/session', () => ({ fetchNetworks: vi.fn() }))

vi.mock('../src/payouts', async (importOriginal) => {
  const actual = await importOriginal()
  return { ...actual, lookupPayoutAddress: vi.fn(), registerPayoutAddress: vi.fn() }
})

const stubs = {
  'va-card': { template: '<div><slot /></div>' },
  'va-card-title': { template: '<div><slot /></div>' },
  'va-card-content': { template: '<div><slot /></div>' },
  'va-input': { template: '<input />', props: ['modelValue'] },
  'va-select': { template: '<select />', props: ['modelValue'] },
  'va-button': { template: '<button><slot /></button>' },
  'va-alert': { template: '<div class="alert"><slot /></div>' }
}

const NETWORKS = [
  { key: 'cardano-preprod', chain: 'cardano', walletNetwork: 'testnet', label: 'Cardano Preprod' },
  { key: 'cardano-mainnet', chain: 'cardano', walletNetwork: 'mainnet', label: 'Cardano Mainnet' }
]

const ADDRESS = 'addr_test1qr9lzxr6amv5ll2wqn7nt2y7spgy0ju70cf85m3pd6cezrr'

async function mountForm() {
  const wrapper = mount(PayoutRegistration, { global: { stubs } })
  await flushPromises()
  return wrapper
}

function buttons(wrapper) {
  const all = wrapper.findAll('button')
  return { look: all[0], register: all[1] }
}

beforeEach(() => {
  fetchNetworks.mockReset()
  fetchNetworks.mockResolvedValue(NETWORKS)
  lookupPayoutAddress.mockReset()
  registerPayoutAddress.mockReset()
})

describe('PayoutRegistration', () => {
  it('offers the providers the api actually routes, and defaults to the first', async () => {
    const wrapper = await mountForm()

    expect(wrapper.vm.providerOptions.map((option) => option.value))
      .toEqual(['cardano-preprod', 'cardano-mainnet'])
    expect(wrapper.vm.provider).toBe('cardano-preprod')
  })

  it('registers the identity, name, provider and address together', async () => {
    registerPayoutAddress.mockResolvedValue({
      externalId: 'github:trevorism', provider: 'cardano-preprod', address: ADDRESS
    })
    const wrapper = await mountForm()
    wrapper.vm.externalId = 'github:trevorism'
    wrapper.vm.name = 'Trevor Brooks'
    wrapper.vm.address = ADDRESS
    await flushPromises()

    await buttons(wrapper).register.trigger('click')
    await flushPromises()

    expect(registerPayoutAddress).toHaveBeenCalledWith({
      externalId: 'github:trevorism',
      name: 'Trevor Brooks',
      provider: 'cardano-preprod',
      address: ADDRESS
    })
    expect(wrapper.text()).toContain('is paid at')
  })

  it('surfaces the reason a registration was refused', async () => {
    registerPayoutAddress.mockRejectedValue({
      response: { status: 400, data: { message: 'Expected a preprod testnet Cardano address (addr_test...)' } }
    })
    const wrapper = await mountForm()
    wrapper.vm.externalId = 'github:trevorism'
    wrapper.vm.address = 'addr1qxmainnet'
    await flushPromises()

    await buttons(wrapper).register.trigger('click')
    await flushPromises()

    expect(wrapper.text()).toContain('preprod testnet Cardano address')
  })

  it('shows an existing registration and fills the address in', async () => {
    lookupPayoutAddress.mockResolvedValue({
      externalId: 'github:trevorism', provider: 'cardano-preprod', address: ADDRESS
    })
    const wrapper = await mountForm()
    wrapper.vm.externalId = 'github:trevorism'
    await flushPromises()

    await buttons(wrapper).look.trigger('click')
    await flushPromises()

    expect(lookupPayoutAddress).toHaveBeenCalledWith('github:trevorism', 'cardano-preprod')
    expect(wrapper.vm.address).toBe(ADDRESS)
    expect(wrapper.text()).toContain(ADDRESS)
  })

  it('treats an unregistered identity as an invitation rather than an error', async () => {
    lookupPayoutAddress.mockRejectedValue({ response: { status: 400, data: { message: 'No vendor is registered' } } })
    const wrapper = await mountForm()
    wrapper.vm.externalId = 'github:stranger'
    await flushPromises()

    await buttons(wrapper).look.trigger('click')
    await flushPromises()

    expect(wrapper.text()).toContain('Not registered on that provider yet')
  })

  it('tells a cardano user which prefix the selected network expects', async () => {
    const wrapper = await mountForm()

    expect(wrapper.vm.expectedPrefix).toBe('addr_test')
    wrapper.vm.provider = 'cardano-mainnet'
    await flushPromises()
    expect(wrapper.vm.expectedPrefix).toBe('addr1')
  })
})
