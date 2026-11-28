<?php

namespace Tests\Feature;

use DOMDocument;
use DOMXPath;
use Illuminate\Support\Facades\DB;
use Tests\TestCase;

class ThemeHomeTest extends TestCase
{
    public function test_guest_can_find_the_server_address_and_both_edition_instructions(): void
    {
        config([
            'app.key' => 'base64:'.base64_encode(random_bytes(32)),
            'database.default' => 'sqlite',
            'database.connections.sqlite.database' => ':memory:',
        ]);
        DB::purge('sqlite');

        // The legacy upgrade consumes a file in the checkout, outside the test database.
        $migrations = collect(glob(database_path('migrations/*.php')))
            ->reject(fn (string $path) => str_ends_with($path, '_process_legacy_upgrade.php'))
            ->values()
            ->all();
        $this->artisan('migrate', ['--path' => $migrations, '--realpath' => true])->assertSuccessful();

        themes()->loadTheme('apexsions');
        view()->getFinder()->prependLocation(base_path('themes/apexsions/views'));

        $response = $this->get(route('home'))->assertOk();
        $document = new DOMDocument;
        $document->loadHTML($response->getContent(), LIBXML_NOERROR | LIBXML_NOWARNING);
        $page = new DOMXPath($document);

        $this->assertSame(1, $page->query('//main//button[@id="apxCopyAddress" and @data-apx-copy="apexsions.com:32348"]')->length);
        $this->assertSame(1, $page->query('//main//a[@href="#getting-started"]')->length);
        $this->assertSame(1, $page->query('//*[@id="getting-started"]//button[@data-apx-copy="apexsions.com:32348"]')->length);
        $this->assertSame(1, $page->query('//*[@id="getting-started"]//button[@data-apx-copy="IP: apexsions.com | Port: 32348"]')->length);
        $this->assertSame(1, $page->query('//*[@id="getting-started"]//code[normalize-space(.)="32348"]')->length);
    }
}
