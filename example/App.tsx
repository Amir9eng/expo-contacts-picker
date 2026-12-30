import {
  getCapabilities,
  pickContactAsync,
  pickContactsAsync,
  pickEmailAsync,
  pickPhoneNumberAsync,
  type Contact,
  type ContactField,
  type PickedValue,
} from 'expo-contacts-picker';
import { useState } from 'react';
import { Button, ScrollView, StatusBar, StyleSheet, Switch, Text, View } from 'react-native';

const ALL_FIELDS: ContactField[] = [
  'phoneNumbers',
  'emails',
  'postalAddresses',
  'organization',
  'birthday',
  'urls',
];

type Result =
  | { kind: 'contacts'; title: string; contacts: Contact[] }
  | { kind: 'value'; title: string; value: PickedValue | null }
  | { kind: 'error'; title: string; message: string };

export default function App() {
  const capabilities = getCapabilities();
  const [fields, setFields] = useState<ContactField[]>(['phoneNumbers', 'emails']);
  const [matchAllFields, setMatchAllFields] = useState(false);
  const [result, setResult] = useState<Result | null>(null);

  async function run(title: string, pick: () => Promise<Result>) {
    try {
      setResult(await pick());
    } catch (error) {
      setResult({ kind: 'error', title, message: String(error) });
    }
  }

  function toggle(field: ContactField) {
    setFields((current) =>
      current.includes(field) ? current.filter((f) => f !== field) : [...current, field]
    );
  }

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.content}>
        <Text style={styles.header}>expo-contacts-picker</Text>
        <Text style={styles.hint}>
          multipleSelection: {String(capabilities.multipleSelection)} · allFields:{' '}
          {String(capabilities.allFields)}
        </Text>

        <Group name="Fields">
          {ALL_FIELDS.map((field) => (
            <View key={field} style={styles.row}>
              <Text>{field}</Text>
              <Switch value={fields.includes(field)} onValueChange={() => toggle(field)} />
            </View>
          ))}
          <View style={styles.row}>
            <Text style={styles.bold}>matchAllFields</Text>
            <Switch value={matchAllFields} onValueChange={setMatchAllFields} />
          </View>
        </Group>

        <Group name="Pick">
          <Button
            title="Pick contacts (up to 3)"
            onPress={() =>
              run('pickContactsAsync', async () => ({
                kind: 'contacts',
                title: 'pickContactsAsync({ limit: 3 })',
                contacts: await pickContactsAsync({ fields, matchAllFields, limit: 3 }),
              }))
            }
          />
          <Button
            title="Pick one contact"
            onPress={() =>
              run('pickContactAsync', async () => {
                const contact = await pickContactAsync({ fields, matchAllFields });
                return {
                  kind: 'contacts',
                  title: 'pickContactAsync()',
                  contacts: contact ? [contact] : [],
                };
              })
            }
          />
          <Button
            title="Pick a phone number"
            onPress={() =>
              run('pickPhoneNumberAsync', async () => ({
                kind: 'value',
                title: 'pickPhoneNumberAsync()',
                value: await pickPhoneNumberAsync(),
              }))
            }
          />
          <Button
            title="Pick an email"
            onPress={() =>
              run('pickEmailAsync', async () => ({
                kind: 'value',
                title: 'pickEmailAsync()',
                value: await pickEmailAsync(),
              }))
            }
          />
        </Group>

        {result ? (
          <Group name={result.title}>
            {result.kind === 'error' ? <Text style={styles.error}>{result.message}</Text> : null}
            {result.kind === 'value' ? (
              result.value ? (
                <Text>
                  {result.value.name}: {result.value.value} ({result.value.label ?? 'no label'})
                </Text>
              ) : (
                <Text style={styles.hint}>Cancelled</Text>
              )
            ) : null}
            {result.kind === 'contacts' ? (
              result.contacts.length === 0 ? (
                <Text style={styles.hint}>Cancelled</Text>
              ) : (
                result.contacts.map((contact) => <ContactCard key={contact.id} contact={contact} />)
              )
            ) : null}
          </Group>
        ) : null}
      </ScrollView>
      <StatusBar barStyle="dark-content" />
    </View>
  );
}

function ContactCard({ contact }: { contact: Contact }) {
  const lines = [
    ...contact.phoneNumbers.map((p) => `📞 ${p.value} (${p.label ?? '-'})`),
    ...contact.emails.map((e) => `✉️ ${e.value} (${e.label ?? '-'})`),
    ...contact.postalAddresses.map((a) => `🏠 ${a.formatted.replace(/\n/g, ', ')}`),
    ...(contact.organization
      ? [
          `🏢 ${[contact.organization.company, contact.organization.jobTitle].filter(Boolean).join(', ')}`,
        ]
      : []),
    ...(contact.birthday
      ? [`🎂 ${contact.birthday.year ?? '----'}-${contact.birthday.month}-${contact.birthday.day}`]
      : []),
    ...contact.urls.map((u) => `🔗 ${u.value}`),
  ];
  return (
    <View style={styles.card}>
      <Text style={styles.bold}>{contact.name || '(no name)'}</Text>
      {lines.map((line, index) => (
        <Text key={index}>{line}</Text>
      ))}
    </View>
  );
}

function Group({ name, children }: { name: string; children: React.ReactNode }) {
  return (
    <View style={styles.group}>
      <Text style={styles.groupHeader}>{name}</Text>
      {children}
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#eee' },
  content: { padding: 20, paddingTop: 60, gap: 16 },
  header: { fontSize: 26, fontWeight: '600' },
  group: { backgroundColor: '#fff', borderRadius: 10, padding: 16, gap: 8 },
  groupHeader: { fontSize: 18, fontWeight: '600', marginBottom: 4 },
  row: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  card: { borderTopWidth: StyleSheet.hairlineWidth, borderColor: '#ccc', paddingTop: 8, gap: 2 },
  bold: { fontWeight: '600' },
  hint: { color: '#666' },
  error: { color: '#d1242f' },
});
