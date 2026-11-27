package io.legado.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BilingualContentMergerTest {

    @Test
    fun `same paragraph count interleaves original and translation`() {
        val result = BilingualContentMerger.merge(
            original = listOf("第一段原文", "第二段原文"),
            translated = listOf("First paragraph", "Second paragraph"),
        )

        assertEquals(
            listOf(
                "第一段原文", "First paragraph",
                "第二段原文", "Second paragraph",
            ),
            result,
        )
    }

    @Test
    fun `extra translated paragraphs are folded into one original paragraph`() {
        val result = BilingualContentMerger.merge(
            original = listOf("原文一", "原文二"),
            translated = listOf("part one", "part two", "part three"),
        )

        assertEquals(
            listOf(
                "原文一", "part one part two",
                "原文二", "part three",
            ),
            result,
        )
    }

    @Test
    fun `missing translations leave the original paragraph alone`() {
        val result = BilingualContentMerger.merge(
            original = listOf("原文一", "原文二", "原文三"),
            translated = listOf("translated one", "translated two"),
        )

        assertEquals(
            listOf(
                "原文一", "translated one",
                "原文二", "translated two",
                "原文三",
            ),
            result,
        )
    }

    @Test
    fun `blank paragraphs are ignored and empty translation falls back to original`() {
        val original = listOf("原文一", " ", "原文二")

        assertEquals(
            listOf("原文一", "translated", "原文二"),
            BilingualContentMerger.merge(original, listOf("translated")),
        )
        assertEquals(original, BilingualContentMerger.merge(original, emptyList()))
    }

    @Test
    fun `image paragraphs stay once and do not shift text pairs`() {
        val result = BilingualContentMerger.merge(
            original = listOf(
            "Chapter I",
            "<img src=\"10804.jpeg\">",
            "Once when I was six years old I saw a magnificent picture in a book, called True Stories from Nature, about the primeval forest. It was a picture of a boa constrictor in the act of swallowing an animal. Here is a copy of the drawing.",
            "The grown-ups' response, this time, was to advise me to lay aside my drawings of boa constrictors, whether from the inside or the outside, and devote myself instead to geography, history, arithmetic and grammar. That is why, at the age of six, I gave up what might have been a magnificent career as a painter. I had been disheartened by the failure of my Drawing Number One and my Drawing Number Two. Grown-ups never understand anything by themselves, and it is tiresome for children to be always and forever explaining things to them.",
        ),
            translated = listOf(
            "第一章",
            "<img src=\"10804.jpeg\">",
            "六岁那年，我在《真实自然故事》一书中看到一幅绝妙的插图，讲的是原始森林。那是一条森蚺正在吞食动物的图画。下面就是这幅画的摹本。",
            "这一次，大人们建议我别再画什么森蚺了，不管是画内部还是外部，而应该专心学习地理、历史、算术和语法。正因如此，我在六岁时便放弃了本可能成为伟大画家的前途。我的第一号作品和第二号作品都未能成功，这令我心灰意冷。大人们自己总是什么也理解不了，而孩子们要不停地向他们解释一切，实在令人厌倦。",
        ),
        )

        assertEquals(
            listOf(
                "Chapter I", "第一章",
                "<img src=\"10804.jpeg\">",
                "Once when I was six years old I saw a magnificent picture in a book, called True Stories from Nature, about the primeval forest. It was a picture of a boa constrictor in the act of swallowing an animal. Here is a copy of the drawing.", "六岁那年，我在《真实自然故事》一书中看到一幅绝妙的插图，讲的是原始森林。那是一条森蚺正在吞食动物的图画。下面就是这幅画的摹本。",
                "The grown-ups' response, this time, was to advise me to lay aside my drawings of boa constrictors, whether from the inside or the outside, and devote myself instead to geography, history, arithmetic and grammar. That is why, at the age of six, I gave up what might have been a magnificent career as a painter. I had been disheartened by the failure of my Drawing Number One and my Drawing Number Two. Grown-ups never understand anything by themselves, and it is tiresome for children to be always and forever explaining things to them.", "这一次，大人们建议我别再画什么森蚺了，不管是画内部还是外部，而应该专心学习地理、历史、算术和语法。正因如此，我在六岁时便放弃了本可能成为伟大画家的前途。我的第一号作品和第二号作品都未能成功，这令我心灰意冷。大人们自己总是什么也理解不了，而孩子们要不停地向他们解释一切，实在令人厌倦。",
            ),
            result,
        )
    }

    @Test
    fun `split translation after the image keeps grown-ups aligned`() {
        val result = BilingualContentMerger.merge(
            original = listOf(
            "The grown-ups' response, this time, was to advise me to lay aside my drawings of boa constrictors, whether from the inside or the outside, and devote myself instead to geography, history, arithmetic and grammar. That is why, at the age of six, I gave up what might have been a magnificent career as a painter. I had been disheartened by the failure of my Drawing Number One and my Drawing Number Two. Grown-ups never understand anything by themselves, and it is tiresome for children to be always and forever explaining things to them.",
            "So then I chose another profession, and learned to pilot airplanes. I have flown a little over all parts of the world; and it is true that geography has been very useful to me. At a glance I can distinguish China from Arizona. If one gets lost in the night, such knowledge is valuable.",
            "In the course of this life I have had a great many encounters with a great many people who have been concerned with matters of consequence. I have lived a great deal among grown-ups. I have seen them intimately, close at hand. And that hasn't much improved my opinion of them.",
            "Whenever I met one of them who seemed to me at all clear-sighted, I tried the experiment of showing him my Drawing Number One, which I have always kept. I would try to find out, so, if this was a person of true understanding. But, whoever it was, he, or she, would always say: \"That is a hat.\"",
            "Then I would never talk to that person about boa constrictors, or primeval forests, or stars. I would bring myself down to his level. I would talk to him about bridge, and golf, and politics, and neckties. And the grown-up would be greatly pleased to have met such a sensible man.",
        ),
            translated = listOf(
            "这一次，大人们建议我别再画什么森蚺了，不管是画内部还是外部，而应该专心学习地理、历史、算术和语法。正因如此，我在六岁时便放弃了本可能成为伟大画家的前途。我的第一号作品和第二号作品都未能成功，这令我心灰意冷。大人们自己总是什么也理解不了，而孩子们要不停地向他们解释一切，实在令人厌倦。",
            "于是我又选择了另一个职业，学习驾驶飞机。我曾飞遍世界各地；诚然，地理知识对我帮助极大。只需一眼，我就能分辨出中国和亚利桑那州。",
            "倘若一个人在黑夜中迷失了方向，这样的知识便弥足珍贵。",
            "在我这一生中，我曾与许许多多关心着要事的人有过诸多交集。我长期与成年人生活在一起，近距离地、深入地了解过他们。然而，这并未多少改善我对他们的看法。",
            "每当我遇到一个在我看来还算目光敏锐的人时，我便试着向他展示我一直珍藏着的“一号画作”，想借此探一探他是否真有见识。可无论遇到的是谁，他或她总是会说：“那不过是一顶帽子。”",
            "于是，我再也不会同那人谈论什么蟒蛇、原始森林或星辰。我会屈尊降贵，让自己与他处于同一层次，同他聊桥牌、高尔夫、政治和领带。而那位成年人则会因能结识一个如此通情达理的人而欣喜不已。",
        ),
        )

        assertEquals(
            listOf(
                "The grown-ups' response, this time, was to advise me to lay aside my drawings of boa constrictors, whether from the inside or the outside, and devote myself instead to geography, history, arithmetic and grammar. That is why, at the age of six, I gave up what might have been a magnificent career as a painter. I had been disheartened by the failure of my Drawing Number One and my Drawing Number Two. Grown-ups never understand anything by themselves, and it is tiresome for children to be always and forever explaining things to them.", "这一次，大人们建议我别再画什么森蚺了，不管是画内部还是外部，而应该专心学习地理、历史、算术和语法。正因如此，我在六岁时便放弃了本可能成为伟大画家的前途。我的第一号作品和第二号作品都未能成功，这令我心灰意冷。大人们自己总是什么也理解不了，而孩子们要不停地向他们解释一切，实在令人厌倦。",
                "So then I chose another profession, and learned to pilot airplanes. I have flown a little over all parts of the world; and it is true that geography has been very useful to me. At a glance I can distinguish China from Arizona. If one gets lost in the night, such knowledge is valuable.", "于是我又选择了另一个职业，学习驾驶飞机。我曾飞遍世界各地；诚然，地理知识对我帮助极大。只需一眼，我就能分辨出中国和亚利桑那州。 倘若一个人在黑夜中迷失了方向，这样的知识便弥足珍贵。",
                "In the course of this life I have had a great many encounters with a great many people who have been concerned with matters of consequence. I have lived a great deal among grown-ups. I have seen them intimately, close at hand. And that hasn't much improved my opinion of them.", "在我这一生中，我曾与许许多多关心着要事的人有过诸多交集。我长期与成年人生活在一起，近距离地、深入地了解过他们。然而，这并未多少改善我对他们的看法。",
                "Whenever I met one of them who seemed to me at all clear-sighted, I tried the experiment of showing him my Drawing Number One, which I have always kept. I would try to find out, so, if this was a person of true understanding. But, whoever it was, he, or she, would always say: \"That is a hat.\"", "每当我遇到一个在我看来还算目光敏锐的人时，我便试着向他展示我一直珍藏着的“一号画作”，想借此探一探他是否真有见识。可无论遇到的是谁，他或她总是会说：“那不过是一顶帽子。”",
                "Then I would never talk to that person about boa constrictors, or primeval forests, or stars. I would bring myself down to his level. I would talk to him about bridge, and golf, and politics, and neckties. And the grown-up would be greatly pleased to have met such a sensible man.", "于是，我再也不会同那人谈论什么蟒蛇、原始森林或星辰。我会屈尊降贵，让自己与他处于同一层次，同他聊桥牌、高尔夫、政治和领带。而那位成年人则会因能结识一个如此通情达理的人而欣喜不已。",
            ),
            result,
        )
    }
}
