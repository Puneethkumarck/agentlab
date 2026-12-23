/** Only such an address may become a link: anything else in a reply could run code on a click. */
export const isWebAddress = (address: string): boolean => /^https?:\/\//.test(address);
