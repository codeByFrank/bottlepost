import { describe, expect, it } from 'vitest'
import { addressOf, bottleIdFromSearch } from './address'

const ID = '11111111-1111-4111-8111-111111111111'

describe('bottleIdFromSearch', () => {
    it('is null on the shore', () => {
        expect(bottleIdFromSearch('')).toBeNull()
    })

    it('reads the bottle from its address', () => {
        expect(bottleIdFromSearch(`?bottle=${ID}`)).toBe(ID)
    })

    it('ignores other parameters, such as an invite code', () => {
        expect(bottleIdFromSearch('?invite=0123456789abcdef0123456789abcdef')).toBeNull()
    })
})

describe('addressOf', () => {
    it('is the root for the shore', () => {
        expect(addressOf(null)).toBe('/')
    })

    it('leads back to the same bottle', () => {
        expect(addressOf(ID)).toBe(`/?bottle=${ID}`)
        expect(bottleIdFromSearch(addressOf(ID).slice(1))).toBe(ID)
    })

    it('never lets an id change the address around it', () => {
        expect(addressOf('a&invite=b#c')).toBe('/?bottle=a%26invite%3Db%23c')
    })
})
