const [removePerson, addPerson] = document.querySelectorAll('.stepper button');
const people = document.getElementById('people');
const share = document.querySelector('.split output');
const dollars = new Intl.NumberFormat('en-US', {
  style: 'currency', currency: 'USD'
});
let count = 4;

function update(next) {
  count = next;
  people.textContent = count === 1 ? '1 person' : count + ' people';
  // Assign the extra cents to the first people, matching the expense ledger.
  const cents = 50400;
  const extra = cents % count;
  const each = Math.floor(cents / count);
  const money = amount => dollars.format(amount / 100).replace(/\.00$/, '');
  share.textContent = extra
    ? `${extra} × ${money(each + 1)} + ${count - extra} × ${money(each)}`
    : money(each) + ' each';
  removePerson.disabled = count === 1;
  addPerson.disabled = count === 12;
}

removePerson.onclick = () => update(count - 1);
addPerson.onclick = () => update(count + 1);
removePerson.hidden = addPerson.hidden = false;
