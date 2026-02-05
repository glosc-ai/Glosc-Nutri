<script setup lang="ts">
const { t } = useI18n();
const session = useSessionStore();
const router = useRouter();

const form = reactive({
    email: "",
    password: "",
});

const isLoading = ref(false);

const submit = async () => {
    isLoading.value = true;
    try {
        await session.login({ ...form });
        await router.push("/profile");
    } finally {
        isLoading.value = false;
    }
};
</script>

<template>
    <section class="mx-auto max-w-md">
        <Card class="rounded-3xl bg-card/80 shadow-sm">
            <CardHeader>
                <CardTitle class="text-2xl font-semibold text-foreground">
                    {{ t("auth.signIn") }}
                </CardTitle>
            </CardHeader>
            <CardContent class="space-y-6">
                <div class="space-y-2">
                    <Label class="text-muted-foreground">
                        {{ t("auth.email") }}
                    </Label>
                    <Input v-model="form.email" type="email" />
                </div>
                <div class="space-y-2">
                    <Label class="text-muted-foreground">
                        {{ t("auth.password") }}
                    </Label>
                    <Input v-model="form.password" type="password" />
                </div>
                <Button class="w-full" :disabled="isLoading" @click="submit">
                    {{ t("auth.signIn") }}
                </Button>
                <p class="text-sm text-muted-foreground">
                    {{ t("auth.noAccount") }}
                    <NuxtLink
                        to="/auth/register"
                        class="font-semibold text-emerald-600"
                    >
                        {{ t("auth.signUp") }}
                    </NuxtLink>
                </p>
            </CardContent>
        </Card>
    </section>
</template>
