/** "2027-01-10" vira "10/01/2027". Sem new Date(): ele leria em UTC e mostraria o dia anterior. */
export const formatDate = (iso: string) => iso.split("-").reverse().join("/");
