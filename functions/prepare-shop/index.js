const { http } = require('@google-cloud/functions-framework');

http('prepareShop', (req, res) => {
  function reply(status, outcome, body) {
    console.log(JSON.stringify({
      message: 'prepareShop',
      outcome,
      categoryCount: body.tags?.length ?? 0
    }));
    return res.status(status).json(body);
  }

  if (req.method !== 'POST') {
    res.set('Allow', 'POST');
    return reply(405, 'method_rejected', { error: 'Use POST.' });
  }
  if (!req.is('application/json')) {
    return reply(415, 'unsupported_media_type', { error: 'Send a JSON body.' });
  }

  const { name, description, tagsText } = req.body ?? {};
  if (typeof name !== 'string' || !name.trim()) {
    return reply(400, 'invalid_name', { error: 'Shop name is required.' });
  }
  if ([description, tagsText].some(value => value != null && typeof value !== 'string')) {
    return reply(400, 'invalid_fields', { error: 'Description and tags must be text.' });
  }

  const categories = (tagsText ?? '').split(',').map(tag => tag.trim().toLowerCase());
  return reply(200, 'prepared', {
    name: name.trim(),
    description: (description ?? '').trim(),
    tags: [...new Set(categories.filter(Boolean))]
  });
});
